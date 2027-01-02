package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.common.domain.Occurrence;
import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.common.Pageable;
import es.codeurjc.students.trainfyre.common.PagedResponse;
import es.codeurjc.students.trainfyre.statistics.application.port.out.IncidencePort;
import es.codeurjc.students.trainfyre.statistics.domain.ConcurrentIncidenceUpdateException;
import es.codeurjc.students.trainfyre.statistics.domain.Incidence;
import es.codeurjc.students.trainfyre.statistics.domain.IncidenceAlreadyExistsException;
import es.codeurjc.students.trainfyre.statistics.domain.IncidenceFilter;
import es.codeurjc.students.trainfyre.statistics.domain.ReportedIncidence;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@AllArgsConstructor
@SecondaryAdapter
@Repository
public class IncidenceJPARepository implements IncidencePort {

    private static final String ID_NOT_NULL = "id should not be null";
    private static final Duration TIME_BETWEEN_NOTES = Duration.ofHours(12);

    private final SpringDataIncidenceRepository repository;
    private final IncidenceCountCache countCache;

    /**
     * Deleting an id that no incidence has does nothing.
     */
    @Override
    public Void delete(UUID id) {
        Objects.requireNonNull(id, ID_NOT_NULL);
        repository.deleteById(id);
        countCache.invalidate();
        return null;
    }

    /**
     * Flushes so a violation of the unique external id surfaces here, not at commit.
     *
     * @throws IncidenceAlreadyExistsException if another incidence of the provider has the same external id
     * @throws ConcurrentIncidenceUpdateException if the incidence was saved by another transaction since it was loaded
     */
    @Override
    public void save(Incidence incidence) {
        Objects.requireNonNull(incidence, "incidence should not be null");
        try {
            repository.saveAndFlush(new IncidenceEntity(incidence));
        } catch (OptimisticLockingFailureException e) {
            throw new ConcurrentIncidenceUpdateException("the incidence " + incidence.getId() + " was changed by another transaction");
        } catch (DataIntegrityViolationException e) {
            if (!violatesExternalIdConstraint(e)) {
                throw e;
            }
            throw new IncidenceAlreadyExistsException("an incidence with external id " + incidence.getExternalId()
                    + " already exists for provider " + incidence.getAffectedNetwork().map().provider());
        }
        countCache.invalidate();
    }

    private static boolean violatesExternalIdConstraint(DataIntegrityViolationException exception) {
        String cause = exception.getMostSpecificCause().getMessage();
        return cause != null && cause.toLowerCase(Locale.ROOT).contains(IncidenceEntity.EXTERNAL_ID_CONSTRAINT);
    }

    /**
     * @throws NoSuchElementException if no incidence has the id, or it is dismissed
     */
    @Override
    public Incidence findById(UUID id, Class<Incidence> incidenceClass) {
        Objects.requireNonNull(id, ID_NOT_NULL);

        return repository.findByIdAndDismissedFalse(id)
                .map(IncidenceEntity::toDomain)
                .orElseThrow(() ->
                        new NoSuchElementException("Incidence not found: " + id));
    }

    @Override
    public Optional<Incidence> findByExternalId(String provider, String externalId) {
        Objects.requireNonNull(provider, "provider should not be null");
        Objects.requireNonNull(externalId, "external id should not be null");

        return repository.findByMapProviderAndExternalId(provider, externalId).map(IncidenceEntity::toDomain);
    }

    /**
     * Incidences expire after a short time, so the ones that start before the instant are few and the caller can
     * filter them by the period it needs.
     */
    @Override
    public List<ReportedIncidence> findAllByMapStartingBefore(DataSource map, ZonedDateTime before) {
        Objects.requireNonNull(map, "map should not be null");
        Objects.requireNonNull(before, "before should not be null");

        return repository.findAllByMapProviderAndMapExternalIdAndTimestampBeforeAndDismissedFalse(map.provider(), map.externalId(), before)
                .stream()
                .map(IncidenceEntity::toReported)
                .toList();
    }

    /**
     * Writes each report only while the end is not known, and otherwise at most every {@link #TIME_BETWEEN_NOTES}, because
     * the providers repeat their reports every minute.
     */
    @Override
    @Transactional
    public void noteReported(UUID id, Instant now) {
        Objects.requireNonNull(id, ID_NOT_NULL);
        Objects.requireNonNull(now, "now should not be null");

        repository.noteReported(id, now, now.minus(TIME_BETWEEN_NOTES));
        repository.noteSeen(id, now);
    }

    @Override
    @Transactional
    public int deleteDismissedAndNotReportedSince(Instant reported) {
        Objects.requireNonNull(reported, "reported should not be null");

        return repository.deleteDismissedAndNotReportedSince(reported);
    }

    @Override
    @Transactional
    public int deleteEndedAndNotReportedSince(Instant end, Instant reported) {
        Objects.requireNonNull(end, "end should not be null");
        Objects.requireNonNull(reported, "reported should not be null");

        int deleted = repository.deleteEndedAndNotReportedSince(end.atZone(ZoneOffset.UTC), reported);
        if (deleted > 0) countCache.invalidate();
        return deleted;
    }

    /**
     * Without a filter the total is the cached one; with it, the ones that match are counted.
     */
    @Override
    public PagedResponse<Incidence> findAll(Pageable pageable, IncidenceFilter filter) {
        Objects.requireNonNull(filter, "filter should not be null");
        if (filter.equals(IncidenceFilter.NONE)) return findAll(pageable);

        Page<IncidenceEntity> result = repository.findAll(
                matching(filter), PageRequest.of(pageable.page(), pageable.size(), Sort.by("id")));

        return new PagedResponse<>(
                result.map(IncidenceEntity::toDomain).getContent(), pageable.page(), pageable.size(), result.getTotalElements());
    }

    /** The incidences that are not dismissed, with the same rules as {@link IncidenceFilter#matches}, for the database. */
    private static Specification<IncidenceEntity> matching(IncidenceFilter filter) {
        return (incidence, query, builder) -> {
            List<Predicate> conditions = new ArrayList<>();
            conditions.add(builder.isFalse(incidence.get("dismissed")));
            if (filter.map() != null) {
                conditions.add(builder.equal(incidence.get("mapProvider"), filter.map().provider()));
                conditions.add(builder.equal(incidence.get("mapExternalId"), filter.map().externalId()));
            }
            if (filter.currentAt() != null) {
                ZonedDateTime now = filter.currentAt().atZone(ZoneOffset.UTC);
                Path<ZonedDateTime> start = incidence.get("timestamp");
                Path<ZonedDateTime> end = incidence.get("endsAt");
                conditions.add(builder.lessThanOrEqualTo(start, now));
                conditions.add(builder.or(
                        builder.greaterThan(end, now),
                        builder.and(builder.equal(end, start), builder.greaterThan(start, now.minus(Occurrence.INSTANT_WINDOW)))));
            }

            return builder.and(conditions.toArray(Predicate[]::new));
        };
    }

    /**
     * Pages are sorted by id, which is random, so they are stable but not chronological. The total comes from
     * a cache that every write invalidates.
     */
    @Override
    public PagedResponse<Incidence> findAll(Pageable pageable) {
        Objects.requireNonNull(pageable, "pageable should not be null");

        Slice<IncidenceEntity> result = repository.findAllSlice(
                PageRequest.of(pageable.page(), pageable.size())
        );

        List<Incidence> content = result.getContent()
                .stream()
                .map(IncidenceEntity::toDomain)
                .toList();

        return new PagedResponse<>(
                content,
                result.getNumber(),
                result.getSize(),
                countCache.getTotalElements()
        );
    }

}
