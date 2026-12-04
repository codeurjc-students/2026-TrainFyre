package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.renfe;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Reads the alerts feed of a GTFS-Realtime provider over HTTP. Renfe publishes it without authentication.
 */
@Component
@Profile("dev")
public class HttpGtfsAlertsFeed implements GtfsAlertsFeed {

    private static final Duration TIMEOUT = Duration.ofSeconds(20);

    private final HttpClient client = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
    private final URI uri;

    public HttpGtfsAlertsFeed(
            @Value("${trainfyre.ingest.renfe.alerts-url:https://gtfsrt.renfe.com/alerts.json}") String url) {
        this.uri = URI.create(url);
    }

    @Override
    public String read() throws IOException {
        HttpRequest request = HttpRequest.newBuilder(uri).timeout(TIMEOUT).GET().build();

        try {
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != 200) {
                throw new IOException("the alerts feed answered with status " + response.statusCode());
            }
            return response.body();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("the reading of the alerts feed was interrupted", e);
        }
    }
}
