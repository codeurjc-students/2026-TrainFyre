package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.renfe;

import java.io.IOException;

/**
 * Where the alerts of a GTFS-Realtime feed are read from, as the JSON text the feed publishes.
 */
public interface GtfsAlertsFeed {

    String read() throws IOException;
}
