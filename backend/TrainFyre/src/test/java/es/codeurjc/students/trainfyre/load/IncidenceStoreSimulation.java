package es.codeurjc.students.trainfyre.load;

import io.gatling.javaapi.core.ChainBuilder;
import io.gatling.javaapi.core.PopulationBuilder;
import io.gatling.javaapi.core.ScenarioBuilder;
import io.gatling.javaapi.core.Simulation;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static io.gatling.javaapi.core.CoreDsl.StringBody;
import static io.gatling.javaapi.core.CoreDsl.constantConcurrentUsers;
import static io.gatling.javaapi.core.CoreDsl.exec;
import static io.gatling.javaapi.core.CoreDsl.jsonPath;
import static io.gatling.javaapi.core.CoreDsl.scenario;
import static io.gatling.javaapi.http.HttpDsl.http;
import static io.gatling.javaapi.http.HttpDsl.status;

/**
 * Measures how many operations on incidences the application completes, to compare its two storages. A fixed number of
 * users repeat one kind of operation without pauses, so the result is the most the machine can do: first they list, then
 * read by id and then write. Everybody shares one session, because signing in would cost more than what is measured.
 * <p>
 * It adds incidences until there are {@code storedIncidences} and does not delete them: run it only against a disposable
 * installation. {@code scripts/compare-incidence-stores.sh} runs it with each storage and different resources.
 */
public final class IncidenceStoreSimulation extends Simulation {

    private static final String BASE_URL = System.getProperty("baseUrl", "https://localhost:443");
    private static final String ADMIN = System.getProperty("loadAdminUsername", "admin@trainfyre.test");
    private static final String PASSWORD = System.getProperty("loadAdminPassword", "admin123456789");
    private static final int STORED_INCIDENCES = Integer.getInteger("storedIncidences", 300);
    private static final int USERS = Integer.getInteger("users", 32);
    private static final Duration WARM_UP = Duration.ofSeconds(Integer.getInteger("warmUpSeconds", 30));
    private static final Duration PHASE = Duration.ofSeconds(Integer.getInteger("phaseSeconds", 30));

    private static final int SETUP_THREADS = 32;
    private static final int PAGE_SIZE = 100;
    private static final String INCIDENCES = "/api/v2/incidences";
    private static final String CONTENT_TYPE = "Content-Type";
    private static final String JSON = "application/json";
    private static final Pattern TOTAL = Pattern.compile("\"totalElements\":(\\d+)");
    private static final Pattern TOKEN = Pattern.compile("\"accessToken\":\"([^\"]+)\"");
    private static final Pattern ID = Pattern.compile("\"id\":\"([^\"]+)\"");

    private volatile String token = "";
    private volatile List<String> ids = List.of();

    public IncidenceStoreSimulation() {
        var protocol = http.baseUrl(BASE_URL)
                .acceptHeader(JSON)
                .acceptEncodingHeader("gzip, deflate")
                .authorizationHeader(session -> "Bearer " + token)
                .shareConnections()
                .disableCaching();

        PopulationBuilder phases = during("0 - Warm-up", WARM_UP, exec(list(" [warm-up]"), read(" [warm-up]"), write(" [warm-up]")))
                .andThen(during("1 - List", PHASE, list(""))
                        .andThen(during("2 - Read by id", PHASE, read(""))
                                .andThen(during("3 - Write", PHASE, write("")))));

        setUp(phases).protocols(protocol);
    }

    private static PopulationBuilder during(String name, Duration duration, ChainBuilder operations) {
        ScenarioBuilder scenario = scenario(name).exec(operations);
        return scenario.injectClosed(constantConcurrentUsers(USERS).during(duration));
    }

    /** The first pages, with the size the web client uses. */
    private static ChainBuilder list(String suffix) {
        return exec(http("List" + suffix)
                .get(session -> INCIDENCES + "?size=" + PAGE_SIZE + "&page=" + ThreadLocalRandom.current().nextInt(3))
                .check(status().is(200)));
    }

    private ChainBuilder read(String suffix) {
        return exec(http("Read by id" + suffix)
                .get(session -> INCIDENCES + "/" + ids.get(ThreadLocalRandom.current().nextInt(ids.size())))
                .check(status().is(200)));
    }

    private static ChainBuilder write(String suffix) {
        return exec(http("Create" + suffix).post(INCIDENCES)
                .header(CONTENT_TYPE, JSON)
                .body(StringBody(newIncidence()))
                .check(status().is(201), jsonPath("$.id").saveAs("created")))
                .exitHereIfFailed()
                .exec(http("Update" + suffix).put(INCIDENCES + "/#{created}")
                        .header(CONTENT_TYPE, JSON)
                        .body(StringBody("{\"description\":{\"name\":\"Changed\",\"summary\":\"Changed by the load test\"}}"))
                        .check(status().is(204)))
                .exec(http("Delete" + suffix).delete(INCIDENCES + "/#{created}").check(status().is(204)));
    }

    /** It starts in a month, so the statistics cycle neither counts it nor deletes it during the test. */
    private static String newIncidence() {
        return """
                {"affectedNetwork":{"provider":"loadtest","mapExternalId":"store","lineExternalIds":["1","2"]},
                 "occurrence":{"timestamp":"%s","duration":"PT5M"},
                 "description":{"name":"Load test","summary":"Incidence created by the load test"},
                 "classification":{"severity":"MODERATE","cause":"WEATHER"}}
                """.formatted(Instant.now().plus(30, ChronoUnit.DAYS));
    }

    @Override
    public void before() {
        try (HttpClient client = trustingClient(); ExecutorService threads = Executors.newFixedThreadPool(SETUP_THREADS)) {
            signIn(client);
            fill(client, threads);
            signIn(client);
            ids = readIds(client);
            System.out.printf("Incidence store: %d incidences stored, %d read by id, %d users%n", total(client), ids.size(), USERS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("The preparation was interrupted", exception);
        } catch (IOException | ExecutionException | GeneralSecurityException exception) {
            throw new IllegalStateException("Could not prepare the comparison", exception);
        }
    }

    private void signIn(HttpClient client) throws IOException, InterruptedException {
        String credentials = "{\"email\":\"" + ADMIN + "\",\"password\":\"" + PASSWORD + "\"}";
        token = firstGroup(TOKEN, send(client, request("/api/v2/auth/login").POST(HttpRequest.BodyPublishers.ofString(credentials)), 200));
    }

    private void fill(HttpClient client, ExecutorService threads) throws IOException, InterruptedException, ExecutionException {
        List<Future<String>> creations = new ArrayList<>();
        for (int missing = STORED_INCIDENCES - total(client); missing > 0; missing--) {
            creations.add(threads.submit(() ->
                    send(client, request(INCIDENCES).POST(HttpRequest.BodyPublishers.ofString(newIncidence())), 201)));
        }
        for (Future<String> creation : creations) creation.get();
    }

    private int total(HttpClient client) throws IOException, InterruptedException {
        return Integer.parseInt(firstGroup(TOTAL, send(client, request(INCIDENCES + "?page=0&size=1").GET(), 200)));
    }

    private List<String> readIds(HttpClient client) throws IOException, InterruptedException {
        String page = send(client, request(INCIDENCES + "?page=0&size=" + Math.min(STORED_INCIDENCES, 5_000)).GET(), 200);
        return ID.matcher(page).results().map((MatchResult match) -> match.group(1)).toList();
    }

    private HttpRequest.Builder request(String path) {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(BASE_URL + path)).header(CONTENT_TYPE, JSON);
        return token.isEmpty() ? request : request.header("Authorization", "Bearer " + token);
    }

    private static String send(HttpClient client, HttpRequest.Builder request, int expected) throws IOException, InterruptedException {
        HttpResponse<String> response = client.send(request.build(), HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != expected) {
            throw new IOException(response.request().uri() + " answered " + response.statusCode() + ": " + response.body());
        }
        return response.body();
    }

    private static String firstGroup(Pattern pattern, String text) throws IOException {
        Matcher matcher = pattern.matcher(text);
        if (!matcher.find()) throw new IOException("Unexpected answer: " + text);
        return matcher.group(1);
    }

    /** Accepts the self-signed certificate of a local installation. */
    private static HttpClient trustingClient() throws GeneralSecurityException {
        X509TrustManager trustEverything = new X509TrustManager() {
            @Override
            public X509Certificate[] getAcceptedIssuers() {
                return new X509Certificate[0];
            }

            @Override
            public void checkClientTrusted(X509Certificate[] chain, String authType) {
                // Never used: the client does not receive connections.
            }

            @Override
            public void checkServerTrusted(X509Certificate[] chain, String authType) {
                // The test only runs against disposable local installations.
            }
        };
        SSLContext context = SSLContext.getInstance("TLS");
        context.init(null, new TrustManager[]{trustEverything}, new SecureRandom());
        return HttpClient.newBuilder().sslContext(context).connectTimeout(Duration.ofSeconds(10)).build();
    }
}
