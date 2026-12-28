package es.codeurjc.students.trainfyre.trips.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.trips.application.port.out.TripPort;
import es.codeurjc.students.trainfyre.trips.domain.LineDay;
import es.codeurjc.students.trainfyre.trips.domain.TimetableChanges;
import es.codeurjc.students.trainfyre.trips.domain.Trip;
import es.codeurjc.students.trainfyre.trips.domain.TripId;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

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

        return repository.findAllOf(lineDay.provider(), lineDay.mapExternalId(), lineDay.lineExternalId(), lineDay.serviceDate())
                .stream()
                .map(TripEntity::toDomain)
                .toList();
    }

    @Override
    public Set<TripId> findIdsInOtherLines(LineDay lineDay, Collection<TripId> ids) {
        Objects.requireNonNull(lineDay, "line day should not be null");
        Objects.requireNonNull(ids, "ids should not be null");

        return repository.findIdsInOtherLines(lineDay.provider(), lineDay.mapExternalId(), lineDay.lineExternalId(), lineDay.serviceDate(),
                        ids.stream().map(TripId::tripExternalId).toList())
                .stream()
                .map(TripEntityId::toDomain)
                .collect(Collectors.toSet());
    }

    @Override
    public List<Trip> findAllBetween(String provider, String mapExternalId, Collection<String> externalIds, LocalDate first, LocalDate last) {
        return List.of();
    }

    @Override
    @Transactional
    public void saveAll(Collection<Trip> trips) {
        Objects.requireNonNull(trips, "trips should not be null");
    }

    @Override
    @Transactional
    public void apply(TimetableChanges changes) {
        Objects.requireNonNull(changes, "changes should not be null");

        repository.deleteAllByIdInBatch(changes.deleted().stream().map(trip -> TripEntityId.of(trip.getId())).toList());
        repository.saveAll(changes.saved().stream().map(TripEntity::new).toList());
    }

    @Override
    @Transactional
    public int deleteBefore(LocalDate serviceDate) {
        Objects.requireNonNull(serviceDate, "service date should not be null");

        return repository.deleteBefore(serviceDate);
    }
}
