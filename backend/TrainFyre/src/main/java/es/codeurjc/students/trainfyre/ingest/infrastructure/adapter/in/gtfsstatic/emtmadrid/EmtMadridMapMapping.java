package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfsstatic.emtmadrid;

import es.codeurjc.students.trainfyre.ingest.domain.NetworkMapReported;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfsstatic.GtfsStaticFeed;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfsstatic.GtfsStaticMapMapping;

import java.net.URI;
import java.util.List;

public class EmtMadridMapMapping implements GtfsStaticMapMapping {

    public static final String PROVIDER = "emt-madrid";
    public static final String MAP_EXTERNAL_ID = "madrid";
    public static final String DEFAULT_FEED_URL = "https://servicios.emtmadrid.es:8443/gtfs/transitemt.zip";

    public EmtMadridMapMapping(String feedUrl) {
    }

    @Override
    public String provider() {
        return PROVIDER;
    }

    @Override
    public URI feedUri() {
        return null;
    }

    @Override
    public List<NetworkMapReported> toReports(GtfsStaticFeed feed) {
        return List.of();
    }
}
