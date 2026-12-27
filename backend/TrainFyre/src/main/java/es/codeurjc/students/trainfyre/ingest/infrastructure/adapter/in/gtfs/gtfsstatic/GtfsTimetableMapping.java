package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic;

import java.util.Optional;

/**
 * What is specific to the timetable of one GTFS static provider: which line of its maps each route belongs to. The timetable
 * is in the zip that its {@link GtfsStaticMapMapping} says, and a provider without this strategy has no timetable.
 */
public interface GtfsTimetableMapping {

    /** The same provider as the one of its maps. */
    String provider();

    /** The line of a {@code route_id}, or empty if it does not follow the format of the provider. */
    Optional<MapLine> lineOf(String routeId);
}
