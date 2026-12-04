package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.renfe;

import java.util.List;

/**
 * Reads the JSON of a GTFS-Realtime alerts feed. Alerts without an id or without text are left out.
 */
class GtfsAlertsParser {

    /**
     * @throws IllegalArgumentException if the text is not a JSON feed
     */
    List<GtfsAlert> parse(String json) {
        throw new UnsupportedOperationException();
    }
}
