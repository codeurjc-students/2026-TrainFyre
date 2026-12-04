package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.metromadrid;

import es.codeurjc.students.trainfyre.ingest.domain.NetworkMapReported;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticFeed;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticMapMapping;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.List;

@Component
@Profile("dev")
@PrimaryAdapter
public class MetroMadridMapMapping implements GtfsStaticMapMapping {

    public static final String PROVIDER = "metro-madrid";
    public static final String MAP_EXTERNAL_ID = "madrid";
    public static final String DEFAULT_FEED_URL =
            "https://crtm.maps.arcgis.com/sharing/rest/content/items/5c7f2951962540d69ffe8f640d94c246/data";

    private final URI feedUri;

    public MetroMadridMapMapping(@Value("${trainfyre.ingest.metro-madrid.gtfs-url:" + DEFAULT_FEED_URL + "}") String feedUrl) {
        this.feedUri = URI.create(feedUrl);
    }

    @Override
    public String provider() {
        throw new UnsupportedOperationException();
    }

    @Override
    public URI feedUri() {
        throw new UnsupportedOperationException();
    }

    @Override
    public List<NetworkMapReported> toReports(GtfsStaticFeed feed) {
        throw new UnsupportedOperationException();
    }
}
