package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic;

import es.codeurjc.students.trainfyre.ingest.domain.GeoPoint;
import es.codeurjc.students.trainfyre.ingest.domain.LineGeometry;
import es.codeurjc.students.trainfyre.ingest.domain.LinePath;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * What the ingestion needs from a GTFS static feed (a zip of CSV files): the routes of {@code routes.txt}. The
 * columns are read by their name, whatever their order, and one that is missing or empty is {@code null}. A row
 * without {@code route_id} is skipped and, if an id is repeated, the first row is kept, because a map cannot have
 * two lines with the same external id. {@link #readWithGeometry(byte[])} also reads where each route runs, from the
 * shapes of its trips in {@code trips.txt} and {@code shapes.txt}: a shape with less than two valid points, or a
 * row with a coordinate or sequence that is not a valid number, is ignored, and a route with none has no geometry.
 * The stops are read apart, because the feed is useful without them.
 */
public record GtfsStaticFeed(List<GtfsRoute> routes, Map<String, LineGeometry> geometries, GtfsStops stops) {

    private static final String ROUTES_FILE = "routes.txt";
    private static final String TRIPS_FILE = "trips.txt";
    private static final String SHAPES_FILE = "shapes.txt";
    private static final int MIN_POINTS_OF_A_PATH = 2;
    private static final String ROUTE_ID = "route_id";
    private static final String SHAPE_ID = "shape_id";

    public GtfsStaticFeed {
        routes = List.copyOf(routes);
        geometries = Map.copyOf(geometries);
    }

    /** A feed that does not give its stops. */
    public GtfsStaticFeed(List<GtfsRoute> routes, Map<String, LineGeometry> geometries) {
        this(routes, geometries, GtfsStops.none());
    }

    /** The same feed with its stops. */
    GtfsStaticFeed with(GtfsStops stops) {
        return new GtfsStaticFeed(routes, geometries, stops);
    }

    /** A feed whose routes have no geometry nor stops. */
    public GtfsStaticFeed(List<GtfsRoute> routes) {
        this(routes, Map.of());
    }

    /** Where the route runs, or {@code null} if the feed does not say. */
    public LineGeometry geometryOf(String routeId) {
        return geometries.get(routeId);
    }

    /**
     * Like {@link #read(byte[])}, and also the geometry of each route: the distinct shapes of its trips.
     *
     * @throws IOException as {@link #read(byte[])}
     */
    public static GtfsStaticFeed readWithGeometry(byte[] zip) throws IOException {
        List<GtfsRoute> routes = null;
        Map<String, Set<String>> shapeIdsByRoute = Map.of();
        Map<String, LinePath> pathsByShape = Map.of();
        try (ZipInputStream entries = new ZipInputStream(new ByteArrayInputStream(zip))) {
            for (ZipEntry entry = entries.getNextEntry(); entry != null; entry = entries.getNextEntry()) {
                CsvTable file = new CsvTable(entries);
                switch (entry.getName()) {
                    case ROUTES_FILE -> routes = readRoutes(file);
                    case TRIPS_FILE -> shapeIdsByRoute = readShapeIdsByRoute(file);
                    case SHAPES_FILE -> pathsByShape = readPathsByShape(file);
                    default -> { /* the other files of the feed are not needed */ }
                }
            }
        }
        if (routes == null) throw new IOException("the GTFS feed has no " + ROUTES_FILE);

        return new GtfsStaticFeed(routes, geometriesOf(shapeIdsByRoute, pathsByShape));
    }

    private static Map<String, LineGeometry> geometriesOf(Map<String, Set<String>> shapeIdsByRoute, Map<String, LinePath> pathsByShape) {
        Map<String, LineGeometry> geometries = new HashMap<>();
        shapeIdsByRoute.forEach((routeId, shapeIds) -> {
            Set<LinePath> paths = new LinkedHashSet<>();
            shapeIds.forEach(shapeId -> {
                LinePath path = pathsByShape.get(shapeId);
                if (path != null) paths.add(path);
            });
            if (!paths.isEmpty()) geometries.put(routeId, new LineGeometry(List.copyOf(paths)));
        });
        return geometries;
    }

    /** The distinct shape ids of the trips of each route, in the order of the file; a trip without shape adds none. */
    private static Map<String, Set<String>> readShapeIdsByRoute(CsvTable file) throws IOException {
        Map<String, Set<String>> shapeIdsByRoute = new LinkedHashMap<>();
        while (file.next()) {
            String routeId = file.value(ROUTE_ID);
            String shapeId = file.value(SHAPE_ID);
            if (routeId != null && shapeId != null) {
                shapeIdsByRoute.computeIfAbsent(routeId, ignored -> new LinkedHashSet<>()).add(shapeId);
            }
        }
        return shapeIdsByRoute;
    }

    /** The path of each shape with its valid points by sequence; a shape with less than two of them has none. */
    private static Map<String, LinePath> readPathsByShape(CsvTable file) throws IOException {
        Map<String, List<SequencedPoint>> pointsByShape = new LinkedHashMap<>();
        while (file.next()) {
            String shapeId = file.value(SHAPE_ID);
            SequencedPoint point = pointOf(file);
            if (shapeId != null && point != null) {
                pointsByShape.computeIfAbsent(shapeId, ignored -> new ArrayList<>()).add(point);
            }
        }

        Map<String, LinePath> paths = new HashMap<>();
        pointsByShape.forEach((shapeId, points) -> {
            if (points.size() < MIN_POINTS_OF_A_PATH) return;

            points.sort(Comparator.comparingLong(SequencedPoint::sequence));
            paths.put(shapeId, new LinePath(points.stream().map(SequencedPoint::point).toList()));
        });
        return paths;
    }

    private static SequencedPoint pointOf(CsvTable file) {
        try {
            return new SequencedPoint(
                    Long.parseLong(file.value("shape_pt_sequence")),
                    new GeoPoint(Double.parseDouble(file.value("shape_pt_lat")), Double.parseDouble(file.value("shape_pt_lon"))));
        } catch (RuntimeException unusable) {
            return null;
        }
    }

    private record SequencedPoint(long sequence, GeoPoint point) {
    }

    /**
     * @throws IOException if the bytes are not a zip, it has no {@code routes.txt} or this has no {@code route_id} column
     */
    public static GtfsStaticFeed read(byte[] zip) throws IOException {
        List<GtfsRoute> routes = new ArrayList<>();
        if (!GtfsZip.readFile(zip, ROUTES_FILE, file -> routes.addAll(readRoutes(file)))) {
            throw new IOException("the GTFS feed has no " + ROUTES_FILE);
        }
        return new GtfsStaticFeed(routes);
    }

    private static List<GtfsRoute> readRoutes(CsvTable file) throws IOException {
        file.requireColumn(ROUTE_ID, ROUTES_FILE);

        List<GtfsRoute> routes = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        while (file.next()) {
            GtfsRoute route = routeOf(file);
            if (route.routeId() != null && ids.add(route.routeId())) routes.add(route);
        }
        return routes;
    }

    private static GtfsRoute routeOf(CsvTable file) {
        return new GtfsRoute(
                file.value(ROUTE_ID), file.value("route_short_name"),
                file.value("route_long_name"), file.value("route_type"),
                file.value("route_color"), file.value("route_text_color"));
    }
}
