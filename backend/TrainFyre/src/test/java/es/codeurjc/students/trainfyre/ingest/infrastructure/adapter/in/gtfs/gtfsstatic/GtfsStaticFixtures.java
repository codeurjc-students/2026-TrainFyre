package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.List;
import java.util.Map;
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
}
