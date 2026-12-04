package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.renfe;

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
public class RenfeMapMapping implements GtfsStaticMapMapping {

    public static final String PROVIDER = "renfe";
    public static final String MADRID_NUCLEUS = "10";
    public static final String DEFAULT_FEED_URL = "https://ssl.renfe.com/ftransit/Fichero_CER_FOMENTO/fomento_transit.zip";

    private final URI feedUri;

    public RenfeMapMapping(@Value("${trainfyre.ingest.renfe.gtfs-url:" + DEFAULT_FEED_URL + "}") String feedUrl) {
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
