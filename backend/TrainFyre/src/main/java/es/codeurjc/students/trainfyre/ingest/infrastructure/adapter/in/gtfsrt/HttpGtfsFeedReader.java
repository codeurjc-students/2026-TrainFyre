package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfsrt;

import java.io.IOException;
import java.net.URI;

public class HttpGtfsFeedReader implements GtfsFeedReader {

    @Override
    public byte[] read(URI uri) throws IOException {
        throw new UnsupportedOperationException();
    }
}
