package es.codeurjc.students.trainfyre.trips.domain.event;

import org.jmolecules.event.annotation.DomainEvent;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * The trips of a line on a service day, as they are known now. It carries the whole day, so whoever listens can replace the
 * one it has. It may be published again without changes.
 *
 * @throws NullPointerException if any value is {@code null}
 */
@DomainEvent
public record LineServiceDaySynchronized(String provider, String mapExternalId, String lineExternalId, LocalDate serviceDate,
                                         List<TripSummary> trips) {

    public LineServiceDaySynchronized {
        Objects.requireNonNull(provider, "provider should not be null");
        Objects.requireNonNull(mapExternalId, "map external id should not be null");
        Objects.requireNonNull(lineExternalId, "line external id should not be null");
        Objects.requireNonNull(serviceDate, "service date should not be null");
        Objects.requireNonNull(trips, "trips should not be null");
        trips = List.copyOf(trips);
    }
}
