package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.renfe;

import es.codeurjc.students.trainfyre.ingest.domain.LineGeometry;
import es.codeurjc.students.trainfyre.ingest.domain.LineName;
import es.codeurjc.students.trainfyre.ingest.domain.MapDescription;
import es.codeurjc.students.trainfyre.ingest.domain.NetworkMapReported;
import es.codeurjc.students.trainfyre.ingest.domain.ReportedLine;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsGeometry;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsRoute;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticFeed;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GeometryGtfsStaticMapMapping;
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
import java.util.Set;
import java.util.regex.Pattern;

/**
 * The Renfe strategy for GTFS static feeds. Its commuter rail zip holds every nucleus of Spain, and a route id is
 * the nucleus, a sequence number and the line ({@code 10T0017C5}: nucleus 10, line C5), the same ids its alerts
 * use, so each nucleus is reported as one map whose external id is its number. The nuclei are the ones of the zip: one that
 * Renfe adds is reported without changing anything here, named by its first line because the zip does not name the nuclei, and one
 * that the zip does not hold is not reported, so a broken or partial file never replaces a map.
 * Renfe publishes a route for each direction and variant, but a rider knows one line, so the routes are joined by line
 * code ({@code C4a} and {@code C4b} are variants of {@code C4}, as in the alerts), and the line takes the name, mode and
 * colors of its first route. The names come padded with spaces before the dash that joins the stations, which is cleaned.
 * Each line also gets the simplified paths of all its routes and the map the envelope of them as bounds.
 */
@Component
@Profile({"dev", "prod"})
@PrimaryAdapter
public class RenfeMapMapping extends GeometryGtfsStaticMapMapping {

    public static final String PROVIDER_ID = "renfe";
    public static final String DEFAULT_FEED_URL = "https://ssl.renfe.com/ftransit/Fichero_CER_FOMENTO/fomento_transit.zip";

    private static final Pattern PADDED_DASH = Pattern.compile("\\s{2,}-\\s*");
    private static final ZoneId ZONE = ZoneId.of("Europe/Madrid");
    private static final String COUNTRY = "ES";
    private static final URI WEBSITE = URI.create("https://www.renfe.com/es/es/cercanias");
    /** How riders know the map of each nucleus. */
    private static final Map<String, String> NAMES = Map.ofEntries(
            Map.entry("10", "Renfe Cercanías Madrid"),
            Map.entry("20", "Renfe Cercanías Asturias"),
            Map.entry("30", "Renfe Cercanías Sevilla"),
            Map.entry("31", "Renfe Cercanías Cádiz"),
            Map.entry("32", "Renfe Cercanías Málaga"),
            Map.entry("40", "Renfe Cercanías Valencia"),
            Map.entry("41", "Renfe Cercanías Murcia/Alicante"),
            Map.entry("45", "Renfe Cercanías Cartagena"),
            Map.entry("46", "Renfe Cercanías Ferrol"),
            Map.entry("47", "Renfe Cercanías León"),
            Map.entry("51", "Rodalies de Catalunya"),
            Map.entry("60", "Renfe Cercanías Bilbao"),
            Map.entry("61", "Renfe Cercanías San Sebastián"),
            Map.entry("62", "Renfe Cercanías Santander"),
            Map.entry("70", "Renfe Cercanías Zaragoza"));
    /** Codes of the zip that no rider knows as a line: a replacement bus and a route without origin, name or color. */
    private static final Set<String> NOT_LINES = Set.of("BUS", "ER24");

    public RenfeMapMapping(@Value("${trainfyre.ingest.renfe.gtfs-url:" + DEFAULT_FEED_URL + "}") String feedUrl) {
        super(PROVIDER_ID, feedUrl);
    }

    @Override
    public List<NetworkMapReported> toReports(GtfsStaticFeed feed) {
        Map<String, Map<String, List<GtfsRoute>>> nuclei = new LinkedHashMap<>();
        for (GtfsRoute route : feed.routes()) {
            RenfeRouteId.parse(route.routeId())
                    .filter(id -> !NOT_LINES.contains(id.line()))
                    .ifPresent(id -> nuclei.computeIfAbsent(id.nucleus(), nucleus -> new LinkedHashMap<>())
                            .computeIfAbsent(id.line(), code -> new ArrayList<>()).add(route));
        }

        return nuclei.entrySet().stream().map(nucleus -> mapOf(nucleus.getKey(), nucleus.getValue(), feed)).toList();
    }

    private static NetworkMapReported mapOf(String nucleus, Map<String, List<GtfsRoute>> routesByLine, GtfsStaticFeed feed) {
        List<ReportedLine> lines = routesByLine.entrySet().stream()
                .map(line -> lineOf(line.getKey(), line.getValue(), feed))
                .toList();
        String name = NAMES.getOrDefault(nucleus, "Renfe Cercanías " + lines.getFirst().name().longName());
        MapDescription description = new MapDescription(name, ZONE, COUNTRY, WEBSITE);

        return new NetworkMapReported(PROVIDER_ID, nucleus, description, GtfsGeometry.boundsOf(lines), lines, feed.stops().stopsOf(lines));
    }

    /** The line takes the name, mode and colors of its first route, and the paths and stops of all of them. */
    private static ReportedLine lineOf(String code, List<GtfsRoute> routes, GtfsStaticFeed feed) {
        GtfsRoute first = routes.getFirst();
        ReportedLine standard = first.toLine();
        String longName = first.longName() == null ? null : PADDED_DASH.matcher(first.longName()).replaceAll(" - ");
        List<String> routeIds = routes.stream().map(GtfsRoute::routeId).toList();
        LineGeometry geometry = GtfsGeometry.of(feed, routeIds, SIMPLIFICATION_TOLERANCE_METERS);

        return new ReportedLine(code, new LineName(code, longName), standard.mode(), standard.colors(), geometry,
                feed.stops().of(routeIds));
    }
}
