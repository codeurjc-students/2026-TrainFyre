package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs;

import java.io.IOException;
import java.net.URI;

/**
 * Where the bytes of a GTFS feed, realtime or static, are read from.
 */
public interface GtfsFeedReader {

    byte[] read(URI uri) throws IOException;
}
