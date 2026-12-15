package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.emtmadrid;

import es.codeurjc.students.trainfyre.ingest.domain.MapDescription;
import es.codeurjc.students.trainfyre.ingest.domain.NetworkMapReported;
import es.codeurjc.students.trainfyre.ingest.domain.ReportedLine;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsGeometry;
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
 * The EMT Madrid strategy for GTFS static feeds: its public zip holds the whole bus network of Madrid, so it is
 * reported as one map whose lines are the routes, by {@code route_id} ({@code 027}, {@code N1}), the same ids its
 * alerts use. Each line also gets its geometry, simplified to five meters, from the shapes of the feed, and the map
 * the smallest rectangle that contains them as bounds. A feed with no routes reports nothing, so a broken or empty file never replaces the map.
 */
@Component
@Profile("dev")
@PrimaryAdapter
public class EmtMadridMapMapping implements GtfsStaticMapMapping {

    public static final String PROVIDER_ID = "emt-madrid";
    public static final String MAP_EXTERNAL_ID = "madrid";
    public static final String DEFAULT_FEED_URL = "https://servicios.emtmadrid.es:8443/gtfs/transitemt.zip";

    private static final double SIMPLIFICATION_TOLERANCE_METERS = 5;
    private static final MapDescription DESCRIPTION = new MapDescription(
            "EMT Madrid", ZoneId.of("Europe/Madrid"), "ES", URI.create("https://www.emtmadrid.es"));

    private final URI feedUri;

    public EmtMadridMapMapping(@Value("${trainfyre.ingest.emt-madrid.gtfs-url:" + DEFAULT_FEED_URL + "}") String feedUrl) {
        this.feedUri = URI.create(feedUrl);
    }

    @Override
    public String provider() {
        return PROVIDER_ID;
    }

    @Override
    public boolean readsGeometry() {
        return true;
    }

    @Override
    public URI feedUri() {
        return feedUri;
    }

    @Override
    public List<NetworkMapReported> toReports(GtfsStaticFeed feed) {
        List<ReportedLine> lines = feed.routes().stream().map(route -> lineOf(route, feed)).toList();
        if (lines.isEmpty()) return List.of();

        return List.of(new NetworkMapReported(PROVIDER_ID, MAP_EXTERNAL_ID, DESCRIPTION, GtfsGeometry.boundsOf(lines), lines));
    }

    private static ReportedLine lineOf(GtfsRoute route, GtfsStaticFeed feed) {
        ReportedLine standard = route.toLine();

        return new ReportedLine(standard.externalId(), standard.name(), standard.mode(), standard.colors(),
                GtfsGeometry.of(feed, List.of(route.routeId()), SIMPLIFICATION_TOLERANCE_METERS));
    }
}
