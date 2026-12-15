package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic;

import es.codeurjc.students.trainfyre.ingest.domain.GeoPoint;
import es.codeurjc.students.trainfyre.ingest.domain.LineGeometry;
import es.codeurjc.students.trainfyre.ingest.domain.LinePath;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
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
 */
public record GtfsStaticFeed(List<GtfsRoute> routes, Map<String, LineGeometry> geometries) {

    private static final String ROUTES_FILE = "routes.txt";
    private static final String TRIPS_FILE = "trips.txt";
    private static final String SHAPES_FILE = "shapes.txt";
    private static final int MIN_POINTS_OF_A_PATH = 2;
    private static final String ROUTE_ID = "route_id";
    private static final String SHAPE_ID = "shape_id";
    private static final String BYTE_ORDER_MARK = "\uFEFF";

    public GtfsStaticFeed {
        routes = List.copyOf(routes);
        geometries = Map.copyOf(geometries);
    }

    /** A feed whose routes have no geometry. */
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
                CsvRecords file = new CsvRecords(new InputStreamReader(entries, StandardCharsets.UTF_8));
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
    private static Map<String, Set<String>> readShapeIdsByRoute(CsvRecords file) throws IOException {
        List<String> header = readHeader(file);
        Map<String, Set<String>> shapeIdsByRoute = new LinkedHashMap<>();
        for (List<String> row = file.next(); !row.isEmpty(); row = file.next()) {
            String routeId = value(header, row, ROUTE_ID);
            String shapeId = value(header, row, SHAPE_ID);
            if (routeId != null && shapeId != null) {
                shapeIdsByRoute.computeIfAbsent(routeId, ignored -> new LinkedHashSet<>()).add(shapeId);
            }
        }
        return shapeIdsByRoute;
    }

    /** The path of each shape with its valid points by sequence; a shape with less than two of them has none. */
    private static Map<String, LinePath> readPathsByShape(CsvRecords file) throws IOException {
        List<String> header = readHeader(file);
        Map<String, List<SequencedPoint>> pointsByShape = new LinkedHashMap<>();
        for (List<String> row = file.next(); !row.isEmpty(); row = file.next()) {
            String shapeId = value(header, row, SHAPE_ID);
            SequencedPoint point = pointOf(header, row);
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

    private static SequencedPoint pointOf(List<String> header, List<String> row) {
        try {
            return new SequencedPoint(
                    Long.parseLong(value(header, row, "shape_pt_sequence")),
                    new GeoPoint(Double.parseDouble(value(header, row, "shape_pt_lat")), Double.parseDouble(value(header, row, "shape_pt_lon"))));
        } catch (RuntimeException unusable) {
            return null;
        }
    }

    private record SequencedPoint(long sequence, GeoPoint point) {
    }

    private static List<String> readHeader(CsvRecords file) throws IOException {
        List<String> header = file.next();
        if (header.isEmpty()) return header;

        header.set(0, header.getFirst().replace(BYTE_ORDER_MARK, ""));
        header.replaceAll(String::strip);
        return header;
    }

    /**
     * @throws IOException if the bytes are not a zip, it has no {@code routes.txt} or this has no {@code route_id} column
     */
    public static GtfsStaticFeed read(byte[] zip) throws IOException {
        try (ZipInputStream entries = new ZipInputStream(new ByteArrayInputStream(zip))) {
            for (ZipEntry entry = entries.getNextEntry(); entry != null; entry = entries.getNextEntry()) {
                if (entry.getName().equals(ROUTES_FILE)) {
                    return new GtfsStaticFeed(readRoutes(new CsvRecords(new InputStreamReader(entries, StandardCharsets.UTF_8))));
                }
            }
        }
        throw new IOException("the GTFS feed has no " + ROUTES_FILE);
    }

    private static List<GtfsRoute> readRoutes(CsvRecords file) throws IOException {
        List<String> header = file.next();
        if (header.isEmpty()) throw new IOException(ROUTES_FILE + " is empty");
        header.set(0, header.getFirst().replace(BYTE_ORDER_MARK, ""));
        if (!header.contains(ROUTE_ID)) throw new IOException(ROUTES_FILE + " has no " + ROUTE_ID + " column");

        List<GtfsRoute> routes = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        for (List<String> row = file.next(); !row.isEmpty(); row = file.next()) {
            GtfsRoute route = routeOf(header, row);
            if (route.routeId() != null && ids.add(route.routeId())) routes.add(route);
        }
        return routes;
    }

    private static GtfsRoute routeOf(List<String> header, List<String> row) {
        return new GtfsRoute(
                value(header, row, ROUTE_ID), value(header, row, "route_short_name"),
                value(header, row, "route_long_name"), value(header, row, "route_type"),
                value(header, row, "route_color"), value(header, row, "route_text_color"));
    }

    private static String value(List<String> header, List<String> row, String column) {
        int index = header.indexOf(column);
        if (index < 0 || index >= row.size()) return null;

        String value = row.get(index).strip();
        return value.isEmpty() ? null : value;
    }
}
