package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.metromadrid;

import es.codeurjc.students.trainfyre.ingest.domain.GeoPoint;
import es.codeurjc.students.trainfyre.ingest.domain.LineGeometry;
import es.codeurjc.students.trainfyre.ingest.domain.LineName;
import es.codeurjc.students.trainfyre.ingest.domain.MapBounds;
import es.codeurjc.students.trainfyre.ingest.domain.MapDescription;
import es.codeurjc.students.trainfyre.ingest.domain.NetworkMapReported;
import es.codeurjc.students.trainfyre.ingest.domain.ReportedLine;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GeometrySimplifier;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsRoute;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticFeed;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticMapMapping;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.ToDoubleFunction;
import java.util.regex.Pattern;

/**
 * The Metro de Madrid strategy for GTFS static feeds: the Consorcio Regional de Transportes publishes the metro
 * network as an open zip with one route for each line (1 to 12, MetroSur and the Ramal), so it is reported as one
 * map whose lines are the routes. A line is identified and named by the code its riders use: {@code L1} to
 * {@code L12} (the short name {@code 1} to {@code 12} with an {@code L}) and {@code R} for the Ramal; a route with
 * no short name uses its {@code route_id}, and routes with the same code are one line. The file starts with a byte order mark,
 * which the reading of the feed already ignores. A feed with no routes reports nothing, so a broken or empty file
 * never replaces the map. It also reads the shapes of the feed: each line gets its geometry, simplified to a tolerance
 * of five meters so it draws and travels lightly, and the map gets as bounds the smallest rectangle that contains
 * all of them, or none if no line has shapes.
 */
@Component
@Profile("dev")
@PrimaryAdapter
public class MetroMadridMapMapping implements GtfsStaticMapMapping {

    public static final String PROVIDER = "metro-madrid";
    public static final String MAP_EXTERNAL_ID = "madrid";
    public static final String DEFAULT_FEED_URL =
            "https://crtm.maps.arcgis.com/sharing/rest/content/items/5c7f2951962540d69ffe8f640d94c246/data";

    private static final double SIMPLIFICATION_TOLERANCE_METERS = 5;
    private static final String LINE_PREFIX = "L";
    private static final Pattern NUMBER = Pattern.compile("\\d+");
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
    public boolean readsGeometry() {
        return true;
    }

    @Override
    public URI feedUri() {
        return feedUri;
    }

    @Override
    public List<NetworkMapReported> toReports(GtfsStaticFeed feed) {
        Map<String, ReportedLine> linesByCode = new LinkedHashMap<>();
        for (GtfsRoute route : feed.routes()) {
            String code = lineCodeOf(route);
            linesByCode.computeIfAbsent(code, ignored -> lineOf(code, route, feed));
        }
        if (linesByCode.isEmpty()) return List.of();

        List<ReportedLine> lines = List.copyOf(linesByCode.values());
        return List.of(new NetworkMapReported(PROVIDER, MAP_EXTERNAL_ID, DESCRIPTION, boundsOf(lines), lines));
    }

    /** {@code L1} for the short name {@code 1}, the short name as it is for {@code R} or {@code ML1}, the route id with none. */
    private static String lineCodeOf(GtfsRoute route) {
        if (route.shortName() == null) return route.routeId();

        return NUMBER.matcher(route.shortName()).matches() ? LINE_PREFIX + route.shortName() : route.shortName();
    }

    private static ReportedLine lineOf(String code, GtfsRoute route, GtfsStaticFeed feed) {
        ReportedLine standard = route.toLine();

        LineGeometry shapes = feed.geometryOf(route.routeId());
        LineGeometry geometry = shapes == null ? null : GeometrySimplifier.simplify(shapes, SIMPLIFICATION_TOLERANCE_METERS);

        return new ReportedLine(code, new LineName(code, route.longName()), standard.mode(), standard.colors(), geometry);
    }

    /** The smallest rectangle that contains every point of the geometries, none if no line has one. */
    private static MapBounds boundsOf(List<ReportedLine> lines) {
        List<GeoPoint> points = lines.stream()
                .map(ReportedLine::geometry)
                .filter(Objects::nonNull)
                .flatMap(geometry -> geometry.paths().stream())
                .flatMap(path -> path.points().stream())
                .toList();
        if (points.isEmpty()) return null;

        return new MapBounds(
                new GeoPoint(minOf(points, GeoPoint::latitude), minOf(points, GeoPoint::longitude)),
                new GeoPoint(maxOf(points, GeoPoint::latitude), maxOf(points, GeoPoint::longitude)));
    }

    private static double minOf(List<GeoPoint> points, ToDoubleFunction<GeoPoint> coordinate) {
        return points.stream().mapToDouble(coordinate).min().orElseThrow();
    }

    private static double maxOf(List<GeoPoint> points, ToDoubleFunction<GeoPoint> coordinate) {
        return points.stream().mapToDouble(coordinate).max().orElseThrow();
    }
}
