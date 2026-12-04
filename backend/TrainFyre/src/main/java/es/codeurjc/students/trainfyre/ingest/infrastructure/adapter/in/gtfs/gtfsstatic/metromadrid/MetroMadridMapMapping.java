package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.metromadrid;

import es.codeurjc.students.trainfyre.ingest.domain.MapDescription;
import es.codeurjc.students.trainfyre.ingest.domain.NetworkMapReported;
import es.codeurjc.students.trainfyre.ingest.domain.ReportedLine;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsRoute;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticFeed;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticMapMapping;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.time.ZoneId;
import java.util.List;

/**
 * The Metro de Madrid strategy for GTFS static feeds: the Consorcio Regional de Transportes publishes the metro
 * network as an open zip with one route for each line (1 to 12, MetroSur and the Ramal), so it is reported as one
 * map whose lines are the routes, by {@code route_id} ({@code 4__1___}). The file starts with a byte order mark,
 * which the reading of the feed already ignores. A feed with no routes reports nothing, so a broken or empty file
 * never replaces the map.
 */
@Component
@Profile("dev")
@PrimaryAdapter
public class MetroMadridMapMapping implements GtfsStaticMapMapping {

    public static final String PROVIDER = "metro-madrid";
    public static final String MAP_EXTERNAL_ID = "madrid";
    public static final String DEFAULT_FEED_URL =
            "https://crtm.maps.arcgis.com/sharing/rest/content/items/5c7f2951962540d69ffe8f640d94c246/data";

    private static final MapDescription DESCRIPTION = new MapDescription(
            "Metro de Madrid", ZoneId.of("Europe/Madrid"), "ES", URI.create("https://www.metromadrid.es"));

    private final URI feedUri;

    public MetroMadridMapMapping(@Value("${trainfyre.ingest.metro-madrid.gtfs-url:" + DEFAULT_FEED_URL + "}") String feedUrl) {
        this.feedUri = URI.create(feedUrl);
    }

    @Override
    public String provider() {
        return PROVIDER;
    }

    @Override
    public URI feedUri() {
        return feedUri;
    }

    @Override
    public List<NetworkMapReported> toReports(GtfsStaticFeed feed) {
        List<ReportedLine> lines = feed.routes().stream().map(GtfsRoute::toLine).toList();
        if (lines.isEmpty()) return List.of();

        return List.of(new NetworkMapReported(PROVIDER, MAP_EXTERNAL_ID, DESCRIPTION, lines));
    }
}
