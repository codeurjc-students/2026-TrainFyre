package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfsrt;

import java.io.IOException;
import java.net.URI;

/**
 * Where the bytes of a GTFS-Realtime feed are read from.
 */
public interface GtfsFeedReader {

    byte[] read(URI uri) throws IOException;
}
