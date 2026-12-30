package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic;

import java.time.LocalDate;
import java.util.Map;
import java.util.Set;

/**
 * How the reading of a timetable went.
 *
 * @param complete whether the zip has everything that it should have
 * @param reportedDays the days that were reported, by the external id of their map
 */
public record TimetableReading(boolean complete, Map<String, Set<LocalDate>> reportedDays) {

    static final TimetableReading NOTHING = new TimetableReading(false, Map.of());

    boolean has(String mapExternalId, LocalDate day) {
        return reportedDays.getOrDefault(mapExternalId, Set.of()).contains(day);
    }
}
