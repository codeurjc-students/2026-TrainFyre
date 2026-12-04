package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfsstatic;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * What the ingestion needs from a GTFS static feed (a zip of CSV files): the routes of {@code routes.txt}. The
 * columns are read by their name, whatever their order, and one that is missing or empty is {@code null}. A row
 * without {@code route_id} is skipped and, if an id is repeated, the first row is kept, because a map cannot have
 * two lines with the same external id.
 */
public record GtfsStaticFeed(List<GtfsRoute> routes) {

    private static final String ROUTES_FILE = "routes.txt";
    private static final char BYTE_ORDER_MARK = '\uFEFF';

    public GtfsStaticFeed {
        routes = List.copyOf(routes);
    }

    /**
     * @throws IOException if the bytes are not a zip, it has no {@code routes.txt} or this has no {@code route_id} column
     */
    public static GtfsStaticFeed read(byte[] zip) throws IOException {
        try (ZipInputStream entries = new ZipInputStream(new ByteArrayInputStream(zip))) {
            for (ZipEntry entry = entries.getNextEntry(); entry != null; entry = entries.getNextEntry()) {
                if (entry.getName().equals(ROUTES_FILE)) {
                    return new GtfsStaticFeed(readRoutes(new InputStreamReader(entries, StandardCharsets.UTF_8)));
                }
            }
        }
        throw new IOException("the GTFS feed has no " + ROUTES_FILE);
    }

    private static List<GtfsRoute> readRoutes(Reader file) throws IOException {
        BufferedReader reader = new BufferedReader(file);
        List<String> header = nextRecord(reader);
        if (header != null && !header.isEmpty() && header.getFirst().startsWith(String.valueOf(BYTE_ORDER_MARK))) {
            header.set(0, header.getFirst().substring(1));
        }
        if (header == null || !header.contains("route_id")) {
            throw new IOException(ROUTES_FILE + " has no route_id column");
        }

        List<GtfsRoute> routes = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        for (List<String> row = nextRecord(reader); row != null; row = nextRecord(reader)) {
            GtfsRoute route = new GtfsRoute(
                    value(header, row, "route_id"), value(header, row, "route_short_name"),
                    value(header, row, "route_long_name"), value(header, row, "route_type"),
                    value(header, row, "route_color"), value(header, row, "route_text_color"));
            if (route.routeId() != null && ids.add(route.routeId())) routes.add(route);
        }
        return routes;
    }

    private static String value(List<String> header, List<String> row, String column) {
        int index = header.indexOf(column);
        if (index < 0 || index >= row.size()) return null;

        String value = row.get(index).strip();
        return value.isEmpty() ? null : value;
    }

    /** The next CSV record, whose quoted values may hold commas, doubled quotes and line breaks; none at the end. */
    private static List<String> nextRecord(BufferedReader reader) throws IOException {
        String line = reader.readLine();
        if (line == null) return null;

        List<String> values = new ArrayList<>();
        StringBuilder value = new StringBuilder();
        boolean quoted = false;
        while (true) {
            for (int i = 0; i < line.length(); i++) {
                char c = line.charAt(i);
                if (quoted && c == '"' && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    value.append('"');
                    i++;
                } else if (c == '"') {
                    quoted = !quoted;
                } else if (c == ',' && !quoted) {
                    values.add(value.toString());
                    value.setLength(0);
                } else {
                    value.append(c);
                }
            }
            if (!quoted) break;

            String continuation = reader.readLine();
            if (continuation == null) break;
            value.append('\n');
            line = continuation;
        }
        values.add(value.toString());
        return values;
    }
}
