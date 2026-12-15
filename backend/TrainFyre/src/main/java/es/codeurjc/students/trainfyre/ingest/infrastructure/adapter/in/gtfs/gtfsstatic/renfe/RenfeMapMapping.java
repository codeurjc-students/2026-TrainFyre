package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.renfe;

import es.codeurjc.students.trainfyre.ingest.domain.LineGeometry;
import es.codeurjc.students.trainfyre.ingest.domain.LineName;
import es.codeurjc.students.trainfyre.ingest.domain.MapDescription;
import es.codeurjc.students.trainfyre.ingest.domain.NetworkMapReported;
import es.codeurjc.students.trainfyre.ingest.domain.ReportedLine;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsGeometry;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsRoute;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticFeed;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticMapMapping;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.renfe.RenfeRouteId;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * The Renfe strategy for GTFS static feeds. Its commuter rail zip holds every nucleus of Spain, and a route id is
 * the nucleus, a sequence number and the line ({@code 10T0017C5}: nucleus 10, line C5), the same ids its alerts
 * use, so only the routes of the Madrid nucleus (10) are reported, as one map. Renfe publishes a route for each
 * direction and variant, but a rider knows one line, so the routes are joined by line code ({@code C4a} and
 * {@code C4b} are variants of {@code C4}, as in the alerts), and the line takes the name, mode and colors of its
 * first route. The names come padded with spaces before the dash that joins the stations, which is cleaned.
 * Each line also gets the simplified paths of all its routes and the map the envelope of them as bounds. A feed with no Madrid routes reports nothing, so a broken or empty file never replaces the map.
 */
@Component
@Profile("dev")
@PrimaryAdapter
public class RenfeMapMapping implements GtfsStaticMapMapping {

    public static final String PROVIDER_ID = "renfe";
    public static final String MADRID_NUCLEUS = "10";
    public static final String DEFAULT_FEED_URL = "https://ssl.renfe.com/ftransit/Fichero_CER_FOMENTO/fomento_transit.zip";

    private static final double SIMPLIFICATION_TOLERANCE_METERS = 5;
    private static final Pattern PADDED_DASH = Pattern.compile("\\s{2,}-\\s*");
    private static final MapDescription DESCRIPTION = new MapDescription(
            "Renfe Cercanías Madrid", ZoneId.of("Europe/Madrid"), "ES", URI.create("https://www.renfe.com/es/es/cercanias"));

    private final URI feedUri;

    public RenfeMapMapping(@Value("${trainfyre.ingest.renfe.gtfs-url:" + DEFAULT_FEED_URL + "}") String feedUrl) {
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
        Map<String, List<GtfsRoute>> routesByLine = new LinkedHashMap<>();
        for (GtfsRoute route : feed.routes()) {
            RenfeRouteId.parse(route.routeId())
                    .filter(id -> id.nucleus().equals(MADRID_NUCLEUS))
                    .ifPresent(id -> routesByLine.computeIfAbsent(id.line(), code -> new ArrayList<>()).add(route));
        }
        if (routesByLine.isEmpty()) return List.of();

        List<ReportedLine> lines = routesByLine.entrySet().stream()
                .map(line -> lineOf(line.getKey(), line.getValue(), feed))
                .toList();
        return List.of(new NetworkMapReported(PROVIDER_ID, MADRID_NUCLEUS, DESCRIPTION, GtfsGeometry.boundsOf(lines), lines));
    }

    /** The line takes the name, mode and colors of its first route and the paths of all of them. */
    private static ReportedLine lineOf(String code, List<GtfsRoute> routes, GtfsStaticFeed feed) {
        GtfsRoute first = routes.getFirst();
        ReportedLine standard = first.toLine();
        String longName = first.longName() == null ? null : PADDED_DASH.matcher(first.longName()).replaceAll(" - ");
        LineGeometry geometry = GtfsGeometry.of(feed, routes.stream().map(GtfsRoute::routeId).toList(), SIMPLIFICATION_TOLERANCE_METERS);

        return new ReportedLine(code, new LineName(code, longName), standard.mode(), standard.colors(), geometry);
    }
}
