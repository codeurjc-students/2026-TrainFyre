package es.codeurjc.students.trainfyre.load;

import io.gatling.javaapi.core.ChainBuilder;
import io.gatling.javaapi.core.PopulationBuilder;
import io.gatling.javaapi.core.ScenarioBuilder;
import io.gatling.javaapi.core.Session;
import io.gatling.javaapi.core.Simulation;
import io.gatling.javaapi.http.HttpProtocolBuilder;
import io.gatling.javaapi.http.HttpRequestActionBuilder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

/**
 * End-to-end load simulation for the TrainFyre REST API.
 *
 * The application must already be running. The simulation prepares a minimum set of
 * incidence records before traffic starts and removes only those records in after().
 * CRUD journeys create and delete their own temporary records.
 */
public final class TrainFyreLoadSimulation extends Simulation {

    private static final String CONTENT_TYPE_JSON = "application/json";
    private static final String AUTHORIZATION_HEADER = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";
    private static final String DEFAULT_BASE_URL = "https://localhost:443";
    private static final String DEFAULT_ADMIN_USERNAME = "admin@trainfyre.test";
    private static final String DEFAULT_ADMIN_PASSWORD = "admin123456789";
    private static final String DEFAULT_NEW_USER_PASSWORD = "LoadTestUser1234!";

    private static final Pattern UUID_PATTERN = Pattern.compile(
            "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}"
    );
    private static final Pattern INCIDENCE_ID_PATTERN = Pattern.compile(
            "\"id\"\\s*:\\s*\"([0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12})\""
    );
    private static final Pattern TOKEN_PATTERN = Pattern.compile(
            "\"accessToken\"\\s*:\\s*\"([^\"]+)\""
    );
    private static final Pattern LINE_ID_PATTERN = Pattern.compile("\"id\"\\s*:\\s*(\\d+)");
    private static final Pattern MAP_SOURCE_PATTERN = Pattern.compile(
            "\"id\":\"([^\"]+)\",\"provider\":\"([^\"]+)\",\"externalId\":\"([^\"]+)\""
    );
    private static final String LOAD_PROVIDER = "loadtest";
    private static final String PROVIDER_WITH_TRAINS = "renfe";
    private static final int WEEKS_OF_THE_CHART = 6;
    private static final String[] LINE_TYPES = {"TRAM", "METRO", "RAIL", "BUS"};

    private final Config config = Config.fromSystemProperties();
    private final String runId = UUID.randomUUID().toString().substring(0, 8);
    private volatile List<String> incidenceIds = List.of();
    private volatile List<SeedMap> seedMaps = List.of();
    private volatile List<PublishedMap> publishedMaps = List.of();
    private volatile List<FollowedStop> followedStops = List.of();
    private final List<String> createdSeedIncidenceIds = new CopyOnWriteArrayList<>();
    private final List<String> createdSeedMapIds = new CopyOnWriteArrayList<>();
    private String avatarFilePath = "";

    public TrainFyreLoadSimulation() {
        validateConfiguration();

        HttpProtocolBuilder httpProtocol = http
                .baseUrl(config.baseUrl())
                .acceptHeader(CONTENT_TYPE_JSON)
                .acceptEncodingHeader("gzip, deflate")
                // Every virtual user is a new visitor, so nothing is answered with a 304 from an earlier visit.
                .disableCaching()
                .userAgentHeader("TrainFyre-load-test/1.0");

        ScenarioBuilder browseScenario = scenario("01 - Public incidence browsing")
                .repeat(3).on(
                        exec(session -> {
                            int[] pageSizes = {10, 20, 50, 300};
                            int pageSize = pageSizes[ThreadLocalRandom.current().nextInt(pageSizes.length)];
                            int pageCount = Math.max(1, (incidenceIds.size() + pageSize - 1) / pageSize);
                            int page = ThreadLocalRandom.current().nextInt(pageCount);
                            return session.set("pageSize", pageSize).set("page", page);
                        })
                        .exec(http("GET /api/v2/incidences")
                                .get("/api/v2/incidences")
                                .queryParam("page", session -> Integer.toString(session.getInt("page")))
                                .queryParam("size", session -> Integer.toString(session.getInt("pageSize")))
                                .check(status().is(200))
                                .check(jsonPath("$.content").exists()))
                        .pause(1, 3)
                );

        ScenarioBuilder loginScenario = scenario("02 - Login")
                .exec(adminLogin())
                .pause(1, 3);

        ScenarioBuilder profileScenario = scenario("03 - Authenticated user profile")
                .exec(adminLogin())
                .exec(http("GET /api/v2/users/me")
                        .get("/api/v2/users/me")
                        .header(AUTHORIZATION_HEADER, BEARER_PREFIX + "#{accessToken}")
                        .check(status().is(200)))
                .pause(1, 3);

        ScenarioBuilder incidenceDetailScenario = scenario("04 - Incidence details")
                .exec(adminLogin())
                .exec(session -> session.set("incidenceId", randomIncidenceId()))
                .exec(http("GET /api/v2/incidences/{id}")
                        .get("/api/v2/incidences/#{incidenceId}")
                        .header(AUTHORIZATION_HEADER, BEARER_PREFIX + "#{accessToken}")
                        .check(status().is(200)))
                .pause(1, 3);

        ScenarioBuilder incidenceCrudScenario = scenario("05 - Incidence create/read/update/delete")
                .exec(adminLogin())
                .exec(session -> session.set("incidenceName", "Load-" + UUID.randomUUID()))
                .exec(http("POST /api/v2/incidences")
                        .post("/api/v2/incidences")
                        .header(AUTHORIZATION_HEADER, BEARER_PREFIX + "#{accessToken}")
                        .asJson()
                        .body(StringBody(session -> createIncidenceBody(session.getString("incidenceName"))))
                        .check(status().is(201))
                        .check(jsonPath("$.id").saveAs("createdIncidenceId")))
                .exitHereIfFailed()
                .pause(Duration.ofMillis(200))
                .exec(http("GET /api/v2/incidences/{id} [created]")
                        .get("/api/v2/incidences/#{createdIncidenceId}")
                        .header(AUTHORIZATION_HEADER, BEARER_PREFIX + "#{accessToken}")
                        .check(status().is(200)))
                .pause(Duration.ofMillis(200))
                .exec(http("PUT /api/v2/incidences/{id}")
                        .put("/api/v2/incidences/#{createdIncidenceId}")
                        .header(AUTHORIZATION_HEADER, BEARER_PREFIX + "#{accessToken}")
                        .asJson()
                        .body(StringBody(session -> updateIncidenceBody()))
                        .check(status().is(204)))
                .pause(Duration.ofMillis(200))
                .exec(http("DELETE /api/v2/incidences/{id}")
                        .delete("/api/v2/incidences/#{createdIncidenceId}")
                        .header(AUTHORIZATION_HEADER, BEARER_PREFIX + "#{accessToken}")
                        .check(status().is(204)));

        ScenarioBuilder userLifecycleScenario = scenario("06 - User registration and self-management")
                .exec(session -> session.set("createdUsername", uniqueUsername()))
                .exec(http("POST /api/v2/users")
                        .post("/api/v2/users")
                        .asJson()
                        .body(StringBody(session -> createUserBody(
                                session.getString("createdUsername"), config.newUserPassword())))
                        .check(status().is(201))
                        .check(jsonPath("$.id").saveAs("createdUserId")))
                .exitHereIfFailed()
                .exec(http("POST /api/v2/auth/login [new user]")
                        .post("/api/v2/auth/login")
                        .asJson()
                        .body(StringBody(session -> loginBody(
                                session.getString("createdUsername"), config.newUserPassword())))
                        .check(status().is(200))
                        .check(jsonPath("$.accessToken").saveAs("userAccessToken")))
                .exitHereIfFailed()
                .pause(Duration.ofMillis(200))
                .exec(http("GET /api/v2/users/me [new user]")
                        .get("/api/v2/users/me")
                        .header(AUTHORIZATION_HEADER, BEARER_PREFIX + "#{userAccessToken}")
                        .check(status().is(200)))
                .pause(Duration.ofMillis(200))
                .exec(http("PUT /api/v2/users/me")
                        .put("/api/v2/users/me")
                        .header(AUTHORIZATION_HEADER, BEARER_PREFIX + "#{userAccessToken}")
                        .asJson()
                        .body(StringBody(session -> updateUserBody(
                                session.getString("createdUsername"), config.newUserPassword())))
                        .check(status().is(204)))
                .pause(Duration.ofMillis(200))
                .exec(http("DELETE /api/v2/users/{id} [owner]")
                        .delete("/api/v2/users/#{createdUserId}")
                        .header(AUTHORIZATION_HEADER, BEARER_PREFIX + "#{userAccessToken}")
                        .asJson()
                        .body(StringBody(deleteUserBody(config.newUserPassword())))
                        .check(status().is(204)));

        ScenarioBuilder avatarScenario = scenario("07 - Avatar upload/read/delete through Garage-backed S3 API")
                .exec(session -> session
                        .set("createdUsername", uniqueUsername())
                        .set("avatarFilePath", avatarFilePath))
                .exec(http("POST /api/v2/users [avatar user]")
                        .post("/api/v2/users")
                        .asJson()
                        .body(StringBody(session -> createUserBody(
                                session.getString("createdUsername"), config.newUserPassword())))
                        .check(status().is(201))
                        .check(jsonPath("$.id").saveAs("createdUserId")))
                .exitHereIfFailed()
                .exec(http("POST /api/v2/auth/login [avatar user]")
                        .post("/api/v2/auth/login")
                        .asJson()
                        .body(StringBody(session -> loginBody(
                                session.getString("createdUsername"), config.newUserPassword())))
                        .check(status().is(200))
                        .check(jsonPath("$.accessToken").saveAs("userAccessToken")))
                .exitHereIfFailed()
                .exec(http("PUT /api/v2/avatars/me [multipart file]")
                        .put("/api/v2/avatars/me")
                        .header(AUTHORIZATION_HEADER, BEARER_PREFIX + "#{userAccessToken}")
                        .formUpload("file", session -> session.getString("avatarFilePath"))
                        .check(status().is(204)))
                .exec(http("GET /api/v2/avatars/me")
                        .get("/api/v2/avatars/me")
                        .header(AUTHORIZATION_HEADER, BEARER_PREFIX + "#{userAccessToken}")
                        .check(status().is(200)))
                .exec(http("DELETE /api/v2/avatars/me")
                        .delete("/api/v2/avatars/me")
                        .header(AUTHORIZATION_HEADER, BEARER_PREFIX + "#{userAccessToken}")
                        .check(status().is(204)))
                .exec(http("DELETE /api/v2/users/{id} [avatar owner]")
                        .delete("/api/v2/users/#{createdUserId}")
                        .header(AUTHORIZATION_HEADER, BEARER_PREFIX + "#{userAccessToken}")
                        .asJson()
                        .body(StringBody(deleteUserBody(config.newUserPassword())))
                        .check(status().is(204)));

        ScenarioBuilder mapBrowseScenario = scenario("08 - Public map browsing")
                .repeat(3).on(
                        exec(session -> {
                            int[] pageSizes = {10, 20, 50, 100};
                            int pageSize = pageSizes[ThreadLocalRandom.current().nextInt(pageSizes.length)];
                            int pageCount = Math.max(1, (seedMaps.size() + pageSize - 1) / pageSize);
                            int page = ThreadLocalRandom.current().nextInt(pageCount);
                            return session.set("mapPageSize", pageSize).set("mapPage", page);
                        })
                        .exec(http("GET /api/v2/maps")
                                .get("/api/v2/maps")
                                .queryParam("page", session -> Integer.toString(session.getInt("mapPage")))
                                .queryParam("size", session -> Integer.toString(session.getInt("mapPageSize")))
                                .check(status().is(200))
                                .check(jsonPath("$.content").exists()))
                        .pause(1, 3)
                );

        ScenarioBuilder mapDetailScenario = scenario("09 - Public map details with lines")
                .exec(session -> withRandomMap(session, "mapId", "mapProvider", "mapExternalId"))
                .exec(http("GET /api/v2/maps/{id}")
                        .get("/api/v2/maps/#{mapId}")
                        .check(status().is(200))
                        .check(jsonPath("$.lines").exists()))
                .pause(1, 3)
                .exec(session -> withRandomMap(session, "mapId", "mapProvider", "mapExternalId"))
                .exec(http("GET /api/v2/maps/sources/{provider}/{externalId}")
                        .get("/api/v2/maps/sources/#{mapProvider}/#{mapExternalId}")
                        .check(status().is(200))
                        .check(jsonPath("$.lines").exists()))
                .pause(1, 3);

        ScenarioBuilder lineReadScenario = scenario("10 - Public line reads")
                .exec(session -> withRandomLine(withRandomMap(session, "mapId", "mapProvider", "mapExternalId")))
                .exec(http("GET /api/v2/maps/{id}/lines")
                        .get("/api/v2/maps/#{mapId}/lines")
                        .check(status().is(200))
                        .check(jsonPath("$[0].id").exists()))
                .pause(1, 3)
                .exec(http("GET /api/v2/maps/{id}/lines/{lineId}")
                        .get("/api/v2/maps/#{mapId}/lines/#{lineId}")
                        .check(status().is(200)))
                .pause(1, 3)
                .exec(http("GET /api/v2/maps/{id}/lines/external/{lineExternalId}")
                        .get("/api/v2/maps/#{mapId}/lines/external/#{lineExternalId}")
                        .check(status().is(200)))
                .pause(1, 3);

        ScenarioBuilder mapCrudScenario = scenario("11 - Map create/read/update/delete")
                .exec(adminLogin())
                .exec(session -> session.set("crudMapExternalId", "crud-" + runId + "-" + UUID.randomUUID()))
                .exec(http("POST /api/v2/maps")
                        .post("/api/v2/maps")
                        .header(AUTHORIZATION_HEADER, BEARER_PREFIX + "#{accessToken}")
                        .asJson()
                        .body(StringBody(session -> createMapBody(
                                session.getString("crudMapExternalId"), "Load map", config.crudMapLines())))
                        .check(status().is(201))
                        .check(jsonPath("$").saveAs("createdMapId")))
                .exitHereIfFailed()
                .pause(Duration.ofMillis(200))
                .exec(http("GET /api/v2/maps/{id} [created]")
                        .get("/api/v2/maps/#{createdMapId}")
                        .check(status().is(200)))
                .pause(Duration.ofMillis(200))
                .exec(http("PUT /api/v2/maps/{id}")
                        .put("/api/v2/maps/#{createdMapId}")
                        .header(AUTHORIZATION_HEADER, BEARER_PREFIX + "#{accessToken}")
                        .asJson()
                        .body(StringBody(session -> mapMetadataBody(
                                session.getString("crudMapExternalId"), "Load map updated")))
                        .check(status().is(204)))
                .pause(Duration.ofMillis(200))
                .exec(http("DELETE /api/v2/maps/{id}")
                        .delete("/api/v2/maps/#{createdMapId}")
                        .header(AUTHORIZATION_HEADER, BEARER_PREFIX + "#{accessToken}")
                        .check(status().is(204)));

        // Each line journey works on its own map, because every write to a map bumps its version and
        // concurrent writes to a shared map would fail with 409 and distort the baseline.
        ScenarioBuilder lineCrudScenario = scenario("12 - Line create/read/update/delete")
                .exec(adminLogin())
                .exec(session -> session.set("crudMapExternalId", "line-crud-" + runId + "-" + UUID.randomUUID()))
                .exec(http("POST /api/v2/maps [for lines]")
                        .post("/api/v2/maps")
                        .header(AUTHORIZATION_HEADER, BEARER_PREFIX + "#{accessToken}")
                        .asJson()
                        .body(StringBody(session -> createMapBody(session.getString("crudMapExternalId"), "Load map", 0)))
                        .check(status().is(201))
                        .check(jsonPath("$").saveAs("createdMapId")))
                .exitHereIfFailed()
                .pause(Duration.ofMillis(200))
                .exec(http("POST /api/v2/maps/{id}/lines")
                        .post("/api/v2/maps/#{createdMapId}/lines")
                        .header(AUTHORIZATION_HEADER, BEARER_PREFIX + "#{accessToken}")
                        .asJson()
                        .body(StringBody(lineBody("CRUD", "CRUD", "Load line", "RAIL")))
                        .check(status().is(201)))
                .pause(Duration.ofMillis(200))
                .exec(http("GET /api/v2/maps/{id}/lines/external/{lineExternalId} [created]")
                        .get("/api/v2/maps/#{createdMapId}/lines/external/CRUD")
                        .check(status().is(200)))
                .pause(Duration.ofMillis(200))
                .exec(http("PATCH /api/v2/maps/{id}/lines/external/{lineExternalId}")
                        .patch("/api/v2/maps/#{createdMapId}/lines/external/CRUD")
                        .header(AUTHORIZATION_HEADER, BEARER_PREFIX + "#{accessToken}")
                        .asJson()
                        .body(StringBody("{\"type\":\"BUS\",\"name\":{\"shortName\":\"CRUD\",\"longName\":\"Load updated\"}}"))
                        .check(status().is(204)))
                .pause(Duration.ofMillis(200))
                .exec(http("DELETE /api/v2/maps/{id}/lines/external/{lineExternalId}")
                        .delete("/api/v2/maps/#{createdMapId}/lines/external/CRUD")
                        .header(AUTHORIZATION_HEADER, BEARER_PREFIX + "#{accessToken}")
                        .check(status().is(204)))
                .pause(Duration.ofMillis(200))
                .exec(http("DELETE /api/v2/maps/{id} [for lines]")
                        .delete("/api/v2/maps/#{createdMapId}")
                        .header(AUTHORIZATION_HEADER, BEARER_PREFIX + "#{accessToken}")
                        .check(status().is(204)));

        // What the web client requests when a rider opens a network: the catalogue, the map, the drawing of its
        // lines, the incidences and the statistics of its lines. It reads the maps that were already stored.
        ScenarioBuilder networkViewScenario = scenario("13 - Rider opens a real network")
                .doIf(session -> !publishedMaps.isEmpty()).then(
                        exec(this::withRandomPublishedMap)
                        .exec(http("GET /api/v2/maps [network view]")
                                .get("/api/v2/maps?page=0&size=20")
                                .check(status().is(200)))
                        .exec(http("GET /api/v2/maps/sources/{provider}/{externalId} [network view]")
                                .get("/api/v2/maps/sources/#{mapProvider}/#{mapExternalId}")
                                .check(status().is(200)))
                        .exec(http("GET /api/v2/maps/{id}/geometry [network view]")
                                .get("/api/v2/maps/#{mapId}/geometry")
                                .header("Accept", "application/geo+json")
                                .check(status().is(200)))
                        .exec(http("GET /api/v2/incidences [network view]")
                                .get("/api/v2/incidences?page=0&size=100")
                                .check(status().is(200)))
                        .pause(1, 3)
                        .exec(http("GET /api/v2/statistics/lines [network view]")
                                .get("/api/v2/statistics/lines?mapId=#{mapId}&granularity=DAY&date=#{yesterday}")
                                .check(status().is(200)))
                        .pause(1, 3)
                );

        // The web asks again for what changes while the page is open, every 20 seconds.
        ScenarioBuilder followLineScenario = scenario("14 - Rider follows a line and one of its stops")
                .doIf(session -> !followedStops.isEmpty()).then(
                        exec(this::withRandomFollowedStop)
                        .exec(http("GET /api/v2/maps/{id}/stops")
                                .get("/api/v2/maps/#{mapId}/stops")
                                .check(status().is(200)))
                        .repeat(3).on(
                                exec(http("GET /api/v2/trips/running")
                                        .get("/api/v2/trips/running?provider=#{mapProvider}&mapExternalId=#{mapExternalId}"
                                                + "&lineExternalId=#{lineExternalId}")
                                        .check(status().is(200)))
                                .exec(http("GET /api/v2/trips/departures")
                                        .get("/api/v2/trips/departures?provider=#{mapProvider}&mapExternalId=#{mapExternalId}"
                                                + "&lineExternalId=#{lineExternalId}&stopExternalId=#{stopExternalId}")
                                        .check(status().is(200)))
                                .pause(20))
                );

        // The chart of the statistics page asks for every period at once.
        ScenarioBuilder reliabilityScenario = scenario("15 - Rider reads the reliability of a map")
                .doIf(session -> !followedStops.isEmpty()).then(
                        exec(this::withRandomFollowedStop)
                        .exec(punctualityOfTheWeek(1).resources(IntStream.rangeClosed(2, WEEKS_OF_THE_CHART)
                                .mapToObj(TrainFyreLoadSimulation::punctualityOfTheWeek)
                                .toArray(HttpRequestActionBuilder[]::new)))
                        .pause(1, 3)
                        .exec(http("GET /api/v2/statistics/punctuality/lines")
                                .get("/api/v2/statistics/punctuality/lines?mapId=#{mapId}&granularity=WEEK&date=" + weeksAgo(1))
                                .check(status().is(200)))
                        .pause(1, 3)
                );

        List<PopulationBuilder> populations = new ArrayList<>();
        addPopulation(populations, browseScenario, config.browseRate());
        addPopulation(populations, loginScenario, config.loginRate());
        addPopulation(populations, profileScenario, config.profileRate());
        addPopulation(populations, incidenceDetailScenario, config.detailRate());
        addPopulation(populations, incidenceCrudScenario, config.incidenceCrudRate());
        addPopulation(populations, userLifecycleScenario, config.userLifecycleRate());
        addPopulation(populations, mapBrowseScenario, config.mapBrowseRate());
        addPopulation(populations, mapDetailScenario, config.mapDetailRate());
        addPopulation(populations, lineReadScenario, config.lineReadRate());
        addPopulation(populations, mapCrudScenario, config.mapCrudRate());
        addPopulation(populations, lineCrudScenario, config.lineCrudRate());
        addPopulation(populations, networkViewScenario, config.networkViewRate());
        addPopulation(populations, followLineScenario, config.followLineRate());
        addPopulation(populations, reliabilityScenario, config.reliabilityRate());
        if (config.includeAvatarTests()) {
            addPopulation(populations, avatarScenario, config.avatarRate());
        }

        setUp(populations.toArray(PopulationBuilder[]::new))
                .protocols(httpProtocol)
                .slos(
                        slo.requests().errorRatio().lt(config.maxFailedPercent()),
                        slo.requests().responseTime().percentile(95).lt(config.maxP95Millis()),
                        slo.requests().responseTime().percentile(99).lt(config.maxP99Millis())
                );
    }

    private void addPopulation(
            List<PopulationBuilder> populations,
            ScenarioBuilder scenario,
            double rate
    ) {
        if ("smoke".equals(config.profile())) {
            populations.add(scenario.injectOpen(atOnceUsers(1)));
        } else if (rate > 0) {
            populations.add(inject(scenario, rate));
        }
    }

    private PopulationBuilder inject(ScenarioBuilder scenario, double rate) {
        return switch (config.profile()) {
            case "realistic" -> scenario.injectOpen(
                    rampUsersPerSec(rate * 0.25).to(rate).during(config.rampUpSeconds()),
                    constantUsersPerSec(rate).during(config.durationSeconds())
            );
            case "stress" -> scenario.injectOpen(
                    rampUsersPerSec(rate * 0.25).to(rate).during(config.stageSeconds()),
                    rampUsersPerSec(rate).to(rate * 2).during(config.stageSeconds()),
                    rampUsersPerSec(rate * 2).to(rate * 4).during(config.stageSeconds())
            );
            case "spike" -> scenario.injectOpen(
                    constantUsersPerSec(rate).during(45),
                    rampUsersPerSec(rate).to(rate * 5).during(15),
                    rampUsersPerSec(rate * 5).to(rate).during(60)
            );
            case "soak" -> scenario.injectOpen(
                    constantUsersPerSec(rate).during(config.soakDurationSeconds())
            );
            default -> throw new IllegalStateException("Unsupported load profile: " + config.profile());
        };
    }

    private static HttpRequestActionBuilder punctualityOfTheWeek(int weeksAgo) {
        return http("GET /api/v2/statistics/punctuality")
                .get("/api/v2/statistics/punctuality?mapId=#{mapId}&granularity=WEEK&date=" + weeksAgo(weeksAgo))
                .check(status().is(200));
    }

    private static LocalDate weeksAgo(int weeks) {
        return LocalDate.now().minusWeeks(weeks);
    }

    private ChainBuilder adminLogin() {
        return exec(http("POST /api/v2/auth/login")
                .post("/api/v2/auth/login")
                .asJson()
                .body(StringBody(loginBody(config.adminUsername(), config.adminPassword())))
                .check(status().is(200))
                .check(jsonPath("$.accessToken").saveAs("accessToken")))
                .exitHereIfFailed();
    }

    @Override
    public void before() {
        try (HttpClient client = createSetupHttpClient()) {
            String token = loginAndGetToken(client, config.adminUsername(), config.adminPassword());
            List<String> ids = readIncidenceIds(client);
            int targetCount = Math.max(10, config.seedIncidenceCount());

            while (ids.size() < targetCount) {
                String id = createSeedIncidence(client, token, ids.size());
                ids.add(id);
                createdSeedIncidenceIds.add(id);
            }

            verifyAdminAccess(client, token, ids.getFirst());
            incidenceIds = List.copyOf(ids);
            publishedMaps = readPublishedMaps(client);
            followedStops = readFollowedStops(client);
            seedMaps = createSeedMaps(client, token);

            if (config.includeAvatarTests()) {
                avatarFilePath = createTemporaryAvatarFile();
            }

            System.out.printf(
                    "TrainFyre load setup: profile=%s, baseUrl=%s, incidences=%d, maps=%d x %d lines, real maps=%d, "
                            + "garageAvatarFlow=%s%n",
                    config.profile(), config.baseUrl(), incidenceIds.size(), seedMaps.size(),
                    config.seedLinesPerMap(), publishedMaps.size(), config.includeAvatarTests()
            );
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Load test preparation was interrupted", exception);
        } catch (Exception exception) {
            throw new IllegalStateException("Could not prepare the TrainFyre load test", exception);
        }
    }

    @Override
    public void after() {
        try (HttpClient client = createSetupHttpClient()) {
            String token = loginAndGetToken(client, config.adminUsername(), config.adminPassword());
            for (String id : createdSeedIncidenceIds) {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(config.baseUrl() + "/api/v2/incidences/" + id))
                        .header(AUTHORIZATION_HEADER, BEARER_PREFIX + token)
                        .DELETE()
                        .build();
                HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() != 204) {
                    System.err.printf(
                            "Could not remove setup incidence %s: HTTP %d%n", id, response.statusCode()
                    );
                }
            }
            for (String id : createdSeedMapIds) {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(config.baseUrl() + "/api/v2/maps/" + id))
                        .header(AUTHORIZATION_HEADER, BEARER_PREFIX + token)
                        .DELETE()
                        .build();
                HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() != 204) {
                    System.err.printf("Could not remove setup map %s: HTTP %d%n", id, response.statusCode());
                }
            }
        } catch (Exception exception) {
            System.err.println("Warning: load-test cleanup failed: " + exception.getMessage());
        } finally {
            if (!avatarFilePath.isBlank()) {
                try {
                    java.nio.file.Files.deleteIfExists(java.nio.file.Path.of(avatarFilePath));
                } catch (IOException exception) {
                    System.err.println("Warning: temporary avatar cleanup failed: " + exception.getMessage());
                }
            }
        }
    }

    private void validateConfiguration() {
        if (!Set.of("smoke", "realistic", "stress", "spike", "soak").contains(config.profile())) {
            throw new IllegalArgumentException(
                    "loadProfile must be one of: smoke, realistic, stress, spike, soak"
            );
        }
        if (config.loadFactor() <= 0
                || config.rampUpSeconds() <= 0
                || config.durationSeconds() <= 0
                || config.stageSeconds() <= 0
                || config.soakDurationSeconds() <= 0
                || config.seedIncidenceCount() <= 0) {
            throw new IllegalArgumentException("Load factor, durations and seed count must be positive");
        }
        if (config.seedMapCount() <= 0 || config.seedLinesPerMap() <= 0 || config.crudMapLines() < 0) {
            throw new IllegalArgumentException(
                    "seedMapCount and seedLinesPerMap must be positive and crudMapLines cannot be negative");
        }
        if (config.maxFailedPercent() < 0
                || config.maxFailedPercent() > 100
                || config.maxP95Millis() <= 0
                || config.maxP99Millis() <= 0) {
            throw new IllegalArgumentException("Assertion thresholds are outside their valid ranges");
        }
    }

    private String randomIncidenceId() {
        return incidenceIds.get(ThreadLocalRandom.current().nextInt(incidenceIds.size()));
    }

    private Session withRandomMap(Session session, String idKey, String providerKey, String externalIdKey) {
        SeedMap map = seedMaps.get(ThreadLocalRandom.current().nextInt(seedMaps.size()));
        return session.set(idKey, map.id()).set(providerKey, map.provider()).set(externalIdKey, map.externalId());
    }

    private Session withRandomPublishedMap(Session session) {
        PublishedMap map = publishedMaps.get(ThreadLocalRandom.current().nextInt(publishedMaps.size()));
        return session
                .set("mapId", map.id())
                .set("mapProvider", map.provider())
                .set("mapExternalId", map.externalId())
                .set("yesterday", LocalDate.now().minusDays(1).toString());
    }

    /** The maps stored before the test, which come from the real sources and carry the geometry of their lines. */
    private List<PublishedMap> readPublishedMaps(HttpClient client) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(config.baseUrl() + "/api/v2/maps?page=0&size=100"))
                .header("Accept", CONTENT_TYPE_JSON)
                .GET()
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IllegalStateException("GET /api/v2/maps failed: HTTP " + response.statusCode());
        }
        return MAP_SOURCE_PATTERN.matcher(response.body()).results()
                .map(match -> new PublishedMap(match.group(1), match.group(2), match.group(3)))
                .filter(map -> !LOAD_PROVIDER.equals(map.provider()))
                .toList();
    }

    private Session withRandomFollowedStop(Session session) {
        FollowedStop stop = followedStops.get(ThreadLocalRandom.current().nextInt(followedStops.size()));
        return session
                .set("mapId", stop.map().id())
                .set("mapProvider", stop.map().provider())
                .set("mapExternalId", stop.map().externalId())
                .set("lineExternalId", stop.lineExternalId())
                .set("stopExternalId", stop.stopExternalId());
    }

    /** A stop in the middle of each line of the only provider that says where its trains are. */
    private List<FollowedStop> readFollowedStops(HttpClient client) throws IOException, InterruptedException {
        List<FollowedStop> stops = new ArrayList<>();
        for (PublishedMap map : publishedMaps) {
            if (!PROVIDER_WITH_TRAINS.equals(map.provider())) continue;

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(config.baseUrl() + "/api/v2/maps/" + map.id() + "/stops"))
                    .header("Accept", CONTENT_TYPE_JSON)
                    .GET()
                    .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new IllegalStateException("GET stops of map " + map.id() + " failed: HTTP " + response.statusCode());
            }
            for (JsonNode line : JsonMapper.shared().readTree(response.body()).path("lines")) {
                JsonNode ofTheLine = line.path("stopExternalIds");
                if (ofTheLine.isEmpty()) continue;
                stops.add(new FollowedStop(map, line.path("externalId").asString(), ofTheLine.get(ofTheLine.size() / 2).asString()));
            }
        }
        return List.copyOf(stops);
    }

    private Session withRandomLine(Session session) {
        SeedMap map = seedMaps.stream()
                .filter(candidate -> candidate.id().equals(session.getString("mapId")))
                .findFirst()
                .orElseThrow();
        ThreadLocalRandom random = ThreadLocalRandom.current();
        return session
                .set("lineId", map.lineIds().get(random.nextInt(map.lineIds().size())))
                .set("lineExternalId", map.lineExternalIds().get(random.nextInt(map.lineExternalIds().size())));
    }

    private List<SeedMap> createSeedMaps(HttpClient client, String token) throws IOException, InterruptedException {
        List<SeedMap> maps = new ArrayList<>();
        for (int index = 0; index < config.seedMapCount(); index++) {
            String externalId = "seed-" + runId + "-" + index;
            HttpRequest create = HttpRequest.newBuilder()
                    .uri(URI.create(config.baseUrl() + "/api/v2/maps"))
                    .header("Content-Type", CONTENT_TYPE_JSON)
                    .header(AUTHORIZATION_HEADER, BEARER_PREFIX + token)
                    .POST(HttpRequest.BodyPublishers.ofString(
                            createMapBody(externalId, "Load seed map " + index, config.seedLinesPerMap())))
                    .build();
            HttpResponse<String> created = client.send(create, HttpResponse.BodyHandlers.ofString());
            if (created.statusCode() != 201) {
                throw new IllegalStateException(
                        "Could not create setup map " + index + ": HTTP " + created.statusCode()
                                + " - " + created.body()
                );
            }
            String id = extractUuid(created.body());
            if (id == null) {
                throw new IllegalStateException("Create map response did not contain a UUID");
            }
            createdSeedMapIds.add(id);
            maps.add(new SeedMap(id, LOAD_PROVIDER, externalId, readLineIds(client, id), lineExternalIds()));
        }
        return List.copyOf(maps);
    }

    private List<Long> readLineIds(HttpClient client, String mapId) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(config.baseUrl() + "/api/v2/maps/" + mapId + "/lines"))
                .header("Accept", CONTENT_TYPE_JSON)
                .GET()
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IllegalStateException(
                    "GET lines of map " + mapId + " failed: HTTP " + response.statusCode() + " - " + response.body()
            );
        }
        Matcher matcher = LINE_ID_PATTERN.matcher(response.body());
        List<Long> ids = new ArrayList<>();
        while (matcher.find()) {
            ids.add(Long.parseLong(matcher.group(1)));
        }
        if (ids.isEmpty()) {
            throw new IllegalStateException("Map " + mapId + " was created without readable lines");
        }
        return List.copyOf(ids);
    }

    private List<String> lineExternalIds() {
        List<String> ids = new ArrayList<>();
        for (int index = 0; index < config.seedLinesPerMap(); index++) {
            ids.add("L" + index);
        }
        return List.copyOf(ids);
    }

    private List<String> readIncidenceIds(HttpClient client) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(config.baseUrl() + "/api/v2/incidences?page=0&size=300"))
                .header("Accept", CONTENT_TYPE_JSON)
                .GET()
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IllegalStateException(
                    "GET /api/v2/incidences failed: HTTP " + response.statusCode() + " - " + response.body()
            );
        }

        Matcher matcher = INCIDENCE_ID_PATTERN.matcher(response.body());
        List<String> ids = new ArrayList<>();
        while (matcher.find()) {
            String id = matcher.group(1);
            if (!ids.contains(id)) {
                ids.add(id);
            }
        }
        return ids;
    }

    private String createSeedIncidence(HttpClient client, String token, int index)
            throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(config.baseUrl() + "/api/v2/incidences"))
                .header("Content-Type", CONTENT_TYPE_JSON)
                .header(AUTHORIZATION_HEADER, BEARER_PREFIX + token)
                .POST(HttpRequest.BodyPublishers.ofString(createIncidenceBody("Load-seed-" + index)))
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 201) {
            throw new IllegalStateException(
                    "Could not create setup incidence " + index + ": HTTP " + response.statusCode()
                            + " - " + response.body()
            );
        }
        String id = extractUuid(response.body());
        if (id == null) {
            throw new IllegalStateException("Create incidence response did not contain a UUID");
        }
        return id;
    }

    private void verifyAdminAccess(HttpClient client, String token, String id)
            throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(config.baseUrl() + "/api/v2/incidences/" + id))
                .header(AUTHORIZATION_HEADER, BEARER_PREFIX + token)
                .GET()
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IllegalStateException(
                    "The configured account can log in but cannot read incidence details (HTTP "
                            + response.statusCode() + "). Use an ADMIN account."
            );
        }
    }

    private String loginAndGetToken(HttpClient client, String username, String password)
            throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(config.baseUrl() + "/api/v2/auth/login"))
                .header("Content-Type", CONTENT_TYPE_JSON)
                .POST(HttpRequest.BodyPublishers.ofString(loginBody(username, password)))
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IllegalStateException(
                    "Login failed for " + username + ": HTTP " + response.statusCode() + " - " + response.body()
            );
        }
        Matcher matcher = TOKEN_PATTERN.matcher(response.body());
        if (!matcher.find()) {
            throw new IllegalStateException("Login response did not contain accessToken");
        }
        return matcher.group(1);
    }

    private static HttpClient createSetupHttpClient() throws Exception {
        X509TrustManager trustManager = new X509TrustManager() {
            @Override
            public X509Certificate[] getAcceptedIssuers() {
                return new X509Certificate[0];
            }

            @Override
            public void checkClientTrusted(X509Certificate[] chain, String authType) {
                // The setup client does not authenticate as a TLS client; this hook is intentionally unused.
            }

            @Override
            public void checkServerTrusted(X509Certificate[] chain, String authType) {
                // This client is restricted to test environments and must accept the local self-signed certificate.
            }
        };

        SSLContext sslContext = SSLContext.getInstance("TLS");
        sslContext.init(null, new TrustManager[]{trustManager}, new SecureRandom());
        return HttpClient.newBuilder()
                .sslContext(sslContext)
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    private static String createTemporaryAvatarFile() throws IOException {
        // Use a realistic image payload instead of a tiny placeholder so Garage writes are measurable.
        int width = 256;
        int height = 256;
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        SplittableRandom random = new SplittableRandom(0x545241494e465952L);

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int red = random.nextInt(256);
                int green = random.nextInt(256);
                int blue = random.nextInt(256);
                image.setRGB(x, y, (red << 16) | (green << 8) | blue);
            }
        }

        java.nio.file.Path path = java.nio.file.Files.createTempFile("trainfyre-load-avatar-", ".png");
        if (!ImageIO.write(image, "png", path.toFile())) {
            java.nio.file.Files.deleteIfExists(path);
            throw new IOException("No PNG writer is available to create the avatar test payload");
        }
        path.toFile().deleteOnExit();
        return path.toAbsolutePath().toString();
    }

    private static String uniqueUsername() {
        return "lt-" + UUID.randomUUID().toString().replace("-", "").substring(0, 24) + "@trainfyre.test";
    }

    private static String createUserBody(String username, String password) {
        return "{\"email\":\"" + jsonEscape(username) + "\",\"password\":\""
                + jsonEscape(password) + "\"}";
    }

    private static String loginBody(String username, String password) {
        return "{\"email\":\"" + jsonEscape(username) + "\",\"password\":\""
                + jsonEscape(password) + "\"}";
    }

    private static String updateUserBody(String username, String currentPassword) {
        return "{\"email\":\"" + jsonEscape("u" + username) + "\",\"currentPassword\":\""
                + jsonEscape(currentPassword) + "\"}";
    }

    private static String deleteUserBody(String currentPassword) {
        return "{\"currentPassword\":\"" + jsonEscape(currentPassword) + "\"}";
    }

    private static String createIncidenceBody(String name) {
        String timestamp = OffsetDateTime.now().plusMinutes(5).toString();
        return "{"
                + "\"affectedNetwork\":{\"provider\":\"renfe\",\"mapExternalId\":\"map-1\",\"lineExternalIds\":[\"line-2\",\"line-3\"]},"
                + "\"occurrence\":{\"timestamp\":\"" + timestamp + "\",\"duration\":\"PT5M\"},"
                + "\"description\":{\"name\":\"" + jsonEscape(name)
                + "\",\"summary\":\"Service interruption created by load test\"},"
                + "\"classification\":{\"severity\":\"MODERATE\",\"cause\":\"WEATHER\"}"
                + "}";
    }

    private static String updateIncidenceBody() {
        return "{\"description\":{"
                + "\"name\":\"Load updated\",\"summary\":\"Updated by load test\"}}";
    }

    private static String mapMetadataBody(String externalId, String name) {
        return "{\"provider\":\"" + LOAD_PROVIDER + "\",\"externalId\":\"" + jsonEscape(externalId)
                + "\",\"name\":\"" + jsonEscape(name) + "\",\"timezone\":\"Europe/Madrid\","
                + "\"country\":\"ES\",\"website\":\"https://www.example.com\"}";
    }

    private static String lineBody(String externalId, String shortName, String longName, String type) {
        return "{\"externalId\":\"" + externalId + "\",\"name\":{\"shortName\":\"" + shortName
                + "\",\"longName\":\"" + longName + "\"},\"type\":\"" + type + "\"}";
    }

    private static String createMapBody(String externalId, String name, int lineCount) {
        StringBuilder lines = new StringBuilder();
        for (int index = 0; index < lineCount; index++) {
            if (index > 0) {
                lines.append(',');
            }
            lines.append(lineBody("L" + index, "L" + index, "Load line " + index,
                    LINE_TYPES[index % LINE_TYPES.length]));
        }
        return "{\"metadata\":" + mapMetadataBody(externalId, name) + ",\"lines\":[" + lines + "]}";
    }

    private static String extractUuid(String body) {
        Matcher matcher = UUID_PATTERN.matcher(body);
        return matcher.find() ? matcher.group() : null;
    }

    private static String jsonEscape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private record PublishedMap(String id, String provider, String externalId) {
    }

    private record FollowedStop(PublishedMap map, String lineExternalId, String stopExternalId) {
    }

    private record SeedMap(
            String id,
            String provider,
            String externalId,
            List<Long> lineIds,
            List<String> lineExternalIds
    ) {
    }

    private record Config(
            String baseUrl,
            String adminUsername,
            String adminPassword,
            String newUserPassword,
            String profile,
            double loadFactor,
            int rampUpSeconds,
            int durationSeconds,
            int stageSeconds,
            int soakDurationSeconds,
            int seedIncidenceCount,
            boolean includeAvatarTests,
            double browseRate,
            double detailRate,
            double profileRate,
            double loginRate,
            double incidenceCrudRate,
            double userLifecycleRate,
            double avatarRate,
            double mapBrowseRate,
            double mapDetailRate,
            double lineReadRate,
            double mapCrudRate,
            double lineCrudRate,
            double networkViewRate,
            double followLineRate,
            double reliabilityRate,
            int seedMapCount,
            int seedLinesPerMap,
            int crudMapLines,
            double maxFailedPercent,
            int maxP95Millis,
            int maxP99Millis
    ) {
        private static Config fromSystemProperties() {
            double loadFactor = doubleProperty("loadFactor", 1.0);
            return new Config(
                    System.getProperty("baseUrl", DEFAULT_BASE_URL).replaceAll("/+$", ""),
                    System.getProperty("loadAdminUsername", DEFAULT_ADMIN_USERNAME),
                    System.getProperty("loadAdminPassword", DEFAULT_ADMIN_PASSWORD),
                    System.getProperty("loadNewUserPassword", DEFAULT_NEW_USER_PASSWORD),
                    System.getProperty("loadProfile", "realistic").toLowerCase(Locale.ROOT),
                    loadFactor,
                    intProperty("rampUpSeconds", 60),
                    intProperty("durationSeconds", 180),
                    intProperty("stageSeconds", 60),
                    intProperty("soakDurationSeconds", 1200),
                    intProperty("seedIncidenceCount", 100),
                    Boolean.parseBoolean(System.getProperty("includeAvatarTests", "true")),
                    doubleProperty("browseRate", 8.0) * loadFactor,
                    doubleProperty("detailRate", 2.0) * loadFactor,
                    doubleProperty("profileRate", 1.0) * loadFactor,
                    doubleProperty("loginRate", 0.5) * loadFactor,
                    doubleProperty("incidenceCrudRate", 0.25) * loadFactor,
                    doubleProperty("userLifecycleRate", 0.10) * loadFactor,
                    doubleProperty("avatarRate", 0.02) * loadFactor,
                    doubleProperty("mapBrowseRate", 6.0) * loadFactor,
                    doubleProperty("mapDetailRate", 4.0) * loadFactor,
                    doubleProperty("lineReadRate", 4.0) * loadFactor,
                    doubleProperty("mapCrudRate", 0.10) * loadFactor,
                    doubleProperty("lineCrudRate", 0.15) * loadFactor,
                    doubleProperty("networkViewRate", 5.0) * loadFactor,
                    doubleProperty("followLineRate", 1.0) * loadFactor,
                    doubleProperty("reliabilityRate", 0.5) * loadFactor,
                    intProperty("seedMapCount", 30),
                    intProperty("seedLinesPerMap", 40),
                    intProperty("crudMapLines", 5),
                    doubleProperty("maxFailedPercent", 2.0),
                    intProperty("maxP95Millis", 1000),
                    intProperty("maxP99Millis", 2000)
            );
        }

        private static int intProperty(String name, int fallback) {
            return Integer.getInteger(name, fallback);
        }

        private static double doubleProperty(String name, double fallback) {
            return Double.parseDouble(System.getProperty(name, Double.toString(fallback)));
        }
    }
}
