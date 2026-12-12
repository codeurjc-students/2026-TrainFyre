package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic;

import es.codeurjc.students.trainfyre.ingest.domain.NetworkMapReported;

import java.net.URI;
import java.util.List;

/**
 * Everything that is specific to one GTFS static provider: where its zip is and which maps it holds. The reading
 * of the zip, the deduplication and the error handling are the same for all of them, so reading a new provider
 * only needs a new implementation of this strategy. A provider that follows the standard turns each
 * {@link GtfsRoute} into a line with {@link GtfsRoute#toLine()}.
 */
public interface GtfsStaticMapMapping {

    /** The provider the reports are attributed to, also used to name the source in the logs. */
    String provider();

    /** Whether the maps carry where the lines run, so the shapes of the feed are read too (more costly). */
    default boolean readsGeometry() {
        return false;
    }

    /** Where the provider publishes its zip. */
    URI feedUri();

    /**
     * The maps of the feed with all their lines, none if it holds none. Two reports of the same feed must not
     * share an external id.
     */
    List<NetworkMapReported> toReports(GtfsStaticFeed feed);
}
