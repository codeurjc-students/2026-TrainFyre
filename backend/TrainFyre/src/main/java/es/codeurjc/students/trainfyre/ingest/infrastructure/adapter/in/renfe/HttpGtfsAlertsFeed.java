package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.renfe;

import java.io.IOException;

/**
 * Reads the alerts feed of a GTFS-Realtime provider over HTTP.
 */
public class HttpGtfsAlertsFeed implements GtfsAlertsFeed {

    public HttpGtfsAlertsFeed(String url) {
        throw new UnsupportedOperationException();
    }

    @Override
    public String read() throws IOException {
        throw new UnsupportedOperationException();
    }
}
