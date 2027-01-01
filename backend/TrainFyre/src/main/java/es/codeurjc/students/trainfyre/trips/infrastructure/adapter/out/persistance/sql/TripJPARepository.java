package es.codeurjc.students.trainfyre.trips.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.common.domain.LineSource;
import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.trips.application.port.out.TripPort;
import es.codeurjc.students.trainfyre.trips.domain.ConcurrentTripUpdateException;
import es.codeurjc.students.trainfyre.trips.domain.LineDay;
import es.codeurjc.students.trainfyre.trips.domain.TimetableChanges;
import es.codeurjc.students.trainfyre.trips.domain.Trip;
import es.codeurjc.students.trainfyre.trips.domain.TripId;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Repository
@SecondaryAdapter
@AllArgsConstructor
public class TripJPARepository implements TripPort {

    private final SpringDataTripRepository repository;

    @Override
    public List<Trip> findAllOf(LineDay lineDay) {
        Objects.requireNonNull(lineDay, "line day should not be null");

        return repository.findAllOf(
                        lineDay.line().map().provider(), lineDay.line().map().externalId(), lineDay.line().externalId(), lineDay.serviceDate())
                .stream()
                .map(TripEntity::toDomain)
                .toList();
    }

    @Override
    public Set<TripId> findIdsInOtherLines(LineDay lineDay, Collection<TripId> ids) {
        Objects.requireNonNull(lineDay, "line day should not be null");
        Objects.requireNonNull(ids, "ids should not be null");

        return repository.findIdsInOtherLines(
                        lineDay.line().map().provider(), lineDay.line().map().externalId(), lineDay.line().externalId(), lineDay.serviceDate(),
                        ids.stream().map(TripId::tripExternalId).toList())
                .stream()
                .map(TripEntityId::toDomain)
                .collect(Collectors.toSet());
    }

    @Override
    public List<Trip> findAllBetween(DataSource map, Collection<String> externalIds, LocalDate first, LocalDate last) {
        Objects.requireNonNull(externalIds, "external ids should not be null");

        return repository.findAllBetween(map.provider(), map.externalId(), externalIds, first, last).stream().map(TripEntity::toDomain).toList();
    }

    @Override
    public List<Trip> findAllSeenSince(LineSource line, Instant since) {
        return repository.findAllSeenSince(line.map().provider(), line.map().externalId(), line.externalId(), since)
                .stream().map(TripEntity::toDomain).toList();
    }

    @Override
    public List<Trip> findAllDepartingSince(LineSource line, Instant since) {
        return repository.findAllDepartingSince(line.map().provider(), line.map().externalId(), line.externalId(), since)
                .stream().map(TripEntity::toDomain).toList();
    }

    @Override
    public boolean hasServiceBegun(DataSource map, LocalDate serviceDate, Instant now) {
        return repository.existsDepartedBy(map.provider(), map.externalId(), List.of(serviceDate.minusDays(1), serviceDate), now);
    }

    @Override
    @Transactional
    public void saveAll(Collection<Trip> trips) {
        Objects.requireNonNull(trips, "trips should not be null");

        write(() -> {
            // Loads them all with one query, so saving each one does not read it again.
            repository.findAllById(trips.stream().map(trip -> TripEntityId.of(trip.getId())).toList());
            repository.saveAll(trips.stream().map(TripEntity::new).toList());
        });
    }

    private void write(Runnable changes) {
        try {
            changes.run();
            repository.flush();
        } catch (OptimisticLockingFailureException e) {
            throw new ConcurrentTripUpdateException("the trips were changed by another transaction");
        }
    }

    @Override
    @Transactional
    public void apply(TimetableChanges changes) {
        Objects.requireNonNull(changes, "changes should not be null");

        write(() -> {
            repository.deleteAll(changes.deleted().stream().map(TripEntity::new).toList());
            repository.saveAll(changes.saved().stream().map(TripEntity::new).toList());
        });
    }

    @Override
    public List<LineDay> findLineDays() {
        return repository.findLineDays().stream().map(LineDayRow::toDomain).toList();
    }

    @Override
    @Transactional
    public int deleteAllOf(LineDay lineDay) {
        return repository.deleteAllOf(
                lineDay.line().map().provider(), lineDay.line().map().externalId(), lineDay.line().externalId(), lineDay.serviceDate());
    }
}
