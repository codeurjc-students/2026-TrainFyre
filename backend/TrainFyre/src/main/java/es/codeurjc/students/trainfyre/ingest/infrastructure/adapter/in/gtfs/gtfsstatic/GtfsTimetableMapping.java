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

    /**
     * Whether a trip has the same id in every file. If it does not, the trips are named by their line, their direction and the
     * hour they leave, so that a new file changes the trips that were stored instead of replacing them by others.
     */
    default boolean keepsTripIds() {
        return true;
    }

    /**
     * Whether its trips are worth keeping with all their stops once their day is over. They are not if the provider never says
     * how they go, because then they are only a copy of the timetable, which is already archived.
     */
    default boolean keepsDetail() {
        return true;
    }
}
