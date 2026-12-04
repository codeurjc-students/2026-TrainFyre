package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfsstatic;

import java.io.IOException;
import java.util.List;

public record GtfsStaticFeed(List<GtfsRoute> routes) {

    public static GtfsStaticFeed read(byte[] zip) throws IOException {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
