package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt;

import com.google.transit.realtime.GtfsRealtime.Alert;
import es.codeurjc.students.trainfyre.ingest.domain.IncidenceReported;

import java.net.URI;
import java.util.List;

/**
 * Everything that is specific to one GTFS-Realtime provider: where its alerts feed is and how one of its alerts
 * becomes incidences. The reading of the feed, the deduplication and the error handling are the same for all of
 * them, so reading a new provider only needs a new implementation of this strategy.
 * <p>
 * The standard only guarantees an alert id, the entities it informs about and some text; providers fill the rest
 * (header, cause, effect, end) as they wish, so an implementation must not assume them.
 */
public interface GtfsAlertMapping {

    /** The provider the reports are attributed to, also used to name the source in the logs. */
    String provider();

    /** Where the provider publishes its alerts, as a protobuf feed. */
    URI feedUri();

    /**
     * The incidences an alert reports, none if it cannot be placed on any network. Two reports of the same feed
     * must not share an external id.
     */
    List<IncidenceReported> toReports(String alertId, Alert alert);
}
