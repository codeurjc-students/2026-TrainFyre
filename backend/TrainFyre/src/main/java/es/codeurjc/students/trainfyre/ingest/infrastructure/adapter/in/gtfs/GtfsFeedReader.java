package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs;

import java.io.IOException;
import java.net.URI;
import java.time.Duration;

/**
 * Where the bytes of a GTFS feed, realtime or static, are read from.
 */
public interface GtfsFeedReader {

    /**
     * @param timeout how long the provider may take to answer
     * @throws IOException if the feed cannot be read or takes longer
     */
    byte[] read(URI uri, Duration timeout) throws IOException;
}
