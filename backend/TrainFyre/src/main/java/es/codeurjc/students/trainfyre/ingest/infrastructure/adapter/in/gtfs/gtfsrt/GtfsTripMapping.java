package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt;

import java.net.URI;

/**
 * Everything that is specific to one GTFS-Realtime provider that says where its vehicles are: for now, where it publishes
 * it. The reading of the feeds and the error handling are the same for all of them.
 */
public interface GtfsTripMapping {

    /** The provider the readings are attributed to, also used to name the source in the logs. */
    String provider();

    /** Where the provider publishes the positions of its vehicles, as a protobuf feed. */
    URI positionsUri();

    /** Where the provider publishes when it expects its vehicles at their stops, as a protobuf feed. */
    URI forecastsUri();
}
