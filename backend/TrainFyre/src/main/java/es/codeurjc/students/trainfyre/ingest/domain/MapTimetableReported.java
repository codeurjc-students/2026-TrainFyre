package es.codeurjc.students.trainfyre.ingest.domain;

import org.jmolecules.event.annotation.DomainEvent;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Objects;
import java.util.Set;

/**
 * The timetable of every line of a map has been reported, each one with its {@link TimetableReported}. A line that is not here has
 * been withdrawn, so its trips of these days are not going to run.
 *
 * @param serviceDates the days that the timetable reaches; it says nothing of the others
 * @throws NullPointerException if any value is {@code null}
 * @throws IllegalArgumentException if an id is blank, or there are no lines
 */
@DomainEvent
public record MapTimetableReported(
        String provider,
        String mapExternalId,
        Set<String> lineExternalIds,
        ZoneId timezone,
        Instant importedAt,
        Set<LocalDate> serviceDates
) {

    public MapTimetableReported {
        provider = ExternalId.of(provider, "provider");
        mapExternalId = ExternalId.of(mapExternalId, "map external id");
        lineExternalIds = Set.copyOf(lineExternalIds);
        if (lineExternalIds.isEmpty()) throw new IllegalArgumentException("a map should have lines");
        Objects.requireNonNull(timezone, "timezone should not be null");
        Objects.requireNonNull(importedAt, "imported at should not be null");
        serviceDates = Set.copyOf(serviceDates);
    }
}
