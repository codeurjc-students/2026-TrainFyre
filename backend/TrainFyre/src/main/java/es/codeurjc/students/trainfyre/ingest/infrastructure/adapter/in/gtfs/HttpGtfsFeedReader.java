package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * Reads a GTFS feed, realtime or static, over HTTP, for the providers that publish it without authentication.
 */
@Component
@Profile({"dev", "prod"})
public class HttpGtfsFeedReader implements GtfsFeedReader {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(20);
    /** The file is kept in memory. The largest one, the timetable of Renfe, has 16 MB. */
    private static final long MAX_BYTES = 64L * 1024 * 1024;

    private final HttpClient client = HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build();

    @Override
    public byte[] read(URI uri, Duration timeout) throws IOException {
        HttpRequest request = HttpRequest.newBuilder(uri).timeout(timeout).GET().build();

        try {
            HttpResponse<byte[]> response = client.send(
                    request, HttpResponse.BodyHandlers.limiting(HttpResponse.BodyHandlers.ofByteArray(), MAX_BYTES));
            if (response.statusCode() != 200) {
                throw new IOException("the feed " + uri + " answered with status " + response.statusCode());
            }
            return response.body();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("the reading of the feed " + uri + " was interrupted", e);
        }
    }
}
