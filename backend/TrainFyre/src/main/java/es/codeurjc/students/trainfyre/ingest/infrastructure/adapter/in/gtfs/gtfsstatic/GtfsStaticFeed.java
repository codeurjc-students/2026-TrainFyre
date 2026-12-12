package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic;

import es.codeurjc.students.trainfyre.ingest.domain.LineGeometry;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * What the ingestion needs from a GTFS static feed (a zip of CSV files): the routes of {@code routes.txt}. The
 * columns are read by their name, whatever their order, and one that is missing or empty is {@code null}. A row
 * without {@code route_id} is skipped and, if an id is repeated, the first row is kept, because a map cannot have
 * two lines with the same external id.
 */
public record GtfsStaticFeed(List<GtfsRoute> routes, Map<String, LineGeometry> geometries) {

    private static final String ROUTES_FILE = "routes.txt";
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
        throw new UnsupportedOperationException("not implemented");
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
        if (header == null) throw new IOException(ROUTES_FILE + " is empty");
        header.set(0, header.getFirst().replace(BYTE_ORDER_MARK, ""));
        if (!header.contains("route_id")) throw new IOException(ROUTES_FILE + " has no route_id column");

        List<GtfsRoute> routes = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        for (List<String> row = file.next(); row != null; row = file.next()) {
            GtfsRoute route = routeOf(header, row);
            if (route.routeId() != null && ids.add(route.routeId())) routes.add(route);
        }
        return routes;
    }

    private static GtfsRoute routeOf(List<String> header, List<String> row) {
        return new GtfsRoute(
                value(header, row, "route_id"), value(header, row, "route_short_name"),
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
