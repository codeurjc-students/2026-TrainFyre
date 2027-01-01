package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic;

import es.codeurjc.students.trainfyre.ingest.domain.GeoPoint;
import es.codeurjc.students.trainfyre.ingest.domain.LineStops;
import es.codeurjc.students.trainfyre.ingest.domain.ReportedStop;
import es.codeurjc.students.trainfyre.ingest.domain.StopSequence;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** Builds the bytes of a GTFS static feed, a zip of CSV files. */
public final class GtfsStaticFixtures {

    private GtfsStaticFixtures() {
    }

    /** The reporter of the tests in which no provider has a timetable. */
    public static GtfsTimetableReporter withoutTimetables() {
        return new GtfsTimetableReporter(null, null, List.of(), Clock.systemUTC());
    }

    /** A zip with the given files, each with its name and its text. */
    public static byte[] zip(Map<String, String> files) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            for (Map.Entry<String, String> file : files.entrySet()) {
                zip.putNextEntry(new ZipEntry(file.getKey()));
                zip.write(file.getValue().getBytes(StandardCharsets.UTF_8));
                zip.closeEntry();
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return bytes.toByteArray();
    }

    /** A zip that only has a {@code routes.txt} with the given text. */
    public static byte[] routesZip(String routes) {
        return zip(Map.of("routes.txt", routes));
    }

    /** The stops of a feed in which each of these routes has a trip that goes through A and B. */
    public static GtfsStops stopsOfRoutes(String... routeIds) {
        Map<String, Map<TripPattern, Integer>> tripsByPattern = new HashMap<>();
        for (String routeId : routeIds) {
            tripsByPattern.put(routeId, Map.of(new TripPattern("0", null, List.of("A", "B")), 1));
        }
        return new GtfsStops(Map.of("A", stop("A"), "B", stop("B")), tripsByPattern);
    }

    /** A trip of that route, which has that headsign and makes those stops. */
    public static GtfsStops stopsOfATrip(String routeId, String headsign, ReportedStop... stops) {
        List<String> stopIds = Stream.of(stops).map(ReportedStop::externalId).toList();
        return new GtfsStops(
                Stream.of(stops).collect(Collectors.toMap(ReportedStop::externalId, Function.identity())),
                Map.of(routeId, Map.of(new TripPattern("0", headsign, stopIds), 1)));
    }

    public static ReportedStop stop(String externalId) {
        return stop(externalId, "Stop " + externalId);
    }

    public static ReportedStop stop(String externalId, String name) {
        return new ReportedStop(externalId, null, name, new GeoPoint(40.0, -3.0));
    }

    /** The stops of a line of {@link #stopsOfRoutes(String...)}. */
    public static LineStops stopsOfALine() {
        return new LineStops(List.of(new StopSequence(null, List.of("A", "B"))), List.of("A", "B"));
    }
}
