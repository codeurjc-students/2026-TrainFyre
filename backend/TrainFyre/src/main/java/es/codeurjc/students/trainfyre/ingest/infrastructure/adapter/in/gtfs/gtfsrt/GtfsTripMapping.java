package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt;

import es.codeurjc.students.trainfyre.ingest.domain.VehicleStatus;

import java.net.URI;
import java.util.Optional;

/**
 * Everything that is specific to one GTFS-Realtime provider that says where its vehicles are: where it publishes it and
 * how it writes its ids. The reading of the feeds and the error handling are the same for all of them.
 */
public interface GtfsTripMapping {

    /** The provider the readings are attributed to, also used to name the source in the logs. */
    String provider();

    /** Where the provider publishes the positions of its vehicles, as a protobuf feed. */
    URI positionsUri();

    /** Where the provider publishes when it expects its vehicles at their stops, as a protobuf feed. */
    URI forecastsUri();

    /** The external id of the map of a trip, or nothing if the id does not follow the format of the provider. */
    Optional<String> mapOf(String tripId);

    /**
     * What a vehicle in transit does with the stop that the provider names: it goes to it, as the standard says, or it has left
     * it.
     */
    VehicleStatus statusInTransit();

    /** The platform that the label of a vehicle names, or nothing if it does not name any. */
    Optional<String> platformIn(String vehicleLabel);

    /** Whether a stop id is a real stop, and not the one that the provider writes when it does not know it. */
    boolean isStop(String stopId);
}
