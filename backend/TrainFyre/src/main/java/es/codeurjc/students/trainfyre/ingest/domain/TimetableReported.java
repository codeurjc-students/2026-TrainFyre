package es.codeurjc.students.trainfyre.ingest.domain;

import org.jmolecules.event.annotation.DomainEvent;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * A data provider has reported the trips of a line on a service day. It carries the whole day, so whoever listens can replace
 * the one it has. A day without trips says that the line has no service; a day that the provider does not know is not reported.
 * <p>
 * The service day is the one the trips belong to, in the time zone of the map: a trip that leaves after midnight may belong
 * to the day before. {@code importedAt} tells which trips had already left when the timetable was read. {@code detailKept} tells
 * whether the trips are worth keeping with all their stops once their day is over, or how the day went is enough.
 *
 * @throws NullPointerException if any value, or any trip, is {@code null}
 * @throws IllegalArgumentException if an id is blank, or two trips share an external id
 */
@DomainEvent
public record TimetableReported(
        String provider,
        String mapExternalId,
        String lineExternalId,
        LocalDate serviceDate,
        ZoneId timezone,
        Instant importedAt,
        List<ScheduledTrip> trips,
        boolean detailKept
) {

    public TimetableReported {
        requireText(provider, "provider");
        requireText(mapExternalId, "map external id");
        requireText(lineExternalId, "line external id");
        Objects.requireNonNull(serviceDate, "service date should not be null");
        Objects.requireNonNull(timezone, "timezone should not be null");
        Objects.requireNonNull(importedAt, "imported at should not be null");
        Objects.requireNonNull(trips, "trips should not be null");
        trips = List.copyOf(trips);
        ensureTripsAreNotRepeated(trips);
    }

    private static void ensureTripsAreNotRepeated(List<ScheduledTrip> trips) {
        Set<String> externalIds = new HashSet<>();
        for (ScheduledTrip trip : trips) {
            if (!externalIds.add(trip.externalId())) {
                throw new IllegalArgumentException("trip external ids should not be duplicated: " + trip.externalId());
            }
        }
    }

    private static void requireText(String value, String name) {
        Objects.requireNonNull(value, name + " should not be null");
        if (value.isBlank()) throw new IllegalArgumentException(name + " should not be blank");
    }
}
