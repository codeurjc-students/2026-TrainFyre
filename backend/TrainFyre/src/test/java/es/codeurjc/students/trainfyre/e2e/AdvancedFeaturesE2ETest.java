package es.codeurjc.students.trainfyre.e2e;

import es.codeurjc.students.trainfyre.PostgresTestConfiguration;
import es.codeurjc.students.trainfyre.ingest.application.port.in.NoteSourceReadingUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportNetworkMapUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportTimetableUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportTripsUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.command.NoteSourceReadingCommand;
import es.codeurjc.students.trainfyre.ingest.domain.ScheduledCall;
import es.codeurjc.students.trainfyre.ingest.domain.ScheduledTrip;
import es.codeurjc.students.trainfyre.ingest.domain.TripCancelled;
import es.codeurjc.students.trainfyre.ingest.domain.TripPosition;
import es.codeurjc.students.trainfyre.ingest.domain.TripReport;
import es.codeurjc.students.trainfyre.ingest.domain.TripsReported;
import es.codeurjc.students.trainfyre.ingest.domain.VehicleStatus;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedKind;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedSource;
import es.codeurjc.students.trainfyre.ingest.domain.status.SourceError;
import es.codeurjc.students.trainfyre.ingest.domain.status.SourceReading;
import es.codeurjc.students.trainfyre.trips.application.port.in.CloseServiceDaysUseCase;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static es.codeurjc.students.trainfyre.ingest.NetworkMapReportedTestBuilder.aLineWithStops;
import static es.codeurjc.students.trainfyre.ingest.NetworkMapReportedTestBuilder.aNetworkMapReported;
import static es.codeurjc.students.trainfyre.ingest.NetworkMapReportedTestBuilder.aStop;
import static es.codeurjc.students.trainfyre.ingest.TimetableReportedTestBuilder.aTimetableReported;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;

/**
 * The advanced functionality from what a provider says to the HTTP response. The application starts as in production, and only
 * the download of the files of the provider is replaced: what they say enters through the ports that the readers use.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.liquibase.enabled=true",
        "spring.jpa.hibernate.ddl-auto=validate",
        "trainfyre.trips.closing.initial-delay=P1D",
        "trainfyre.statistics.cycle.initial-delay=P1D",
        "trainfyre.admin.email=" + AdvancedFeaturesE2ETest.ADMIN,
        "trainfyre.admin.password=" + AdvancedFeaturesE2ETest.PASSWORD
})
@Import(PostgresTestConfiguration.class)
class AdvancedFeaturesE2ETest {

    static final String ADMIN = "admin@trainfyre.test";
    static final String PASSWORD = "a-long-password";

    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");
    private static final String PROVIDER = "renfe";
    private static final String LINE = "027";
    private static final Duration LENGTH = Duration.ofMinutes(30);

    @LocalServerPort
    private int port;

    @Autowired
    private ReportNetworkMapUseCase reportNetworkMapUseCase;
    @Autowired
    private ReportTimetableUseCase reportTimetableUseCase;
    @Autowired
    private ReportTripsUseCase reportTripsUseCase;
    @Autowired
    private NoteSourceReadingUseCase noteSourceReadingUseCase;
    @Autowired
    private CloseServiceDaysUseCase closeServiceDaysUseCase;

    @Test
    void shouldShowTheStopsOfALineInTheirOrder() {
        importMap("stops");

        api().get("/api/v2/maps/sources/renfe/stops/stops").then().statusCode(200)
                .body("stops.externalId", contains("A", "B", "C"))
                .body("lines[0].externalId", equalTo(LINE))
                .body("lines[0].stopSequences[0].stopExternalIds", contains("A", "B", "C"))
                .body("lines[0].stopSequences[1].stopExternalIds", contains("C", "B", "A"));
    }

    @Test
    void shouldShowWhereATrainIsAndHowLateItLeavesTheNextStops() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        Instant departure = now.minus(Duration.ofMinutes(20));
        importMap("running");
        importTimetable("running", LocalDate.ofInstant(departure, MADRID), departure.minus(Duration.ofHours(1)), aTrain("late", departure));

        // It should have left B five minutes ago, and it is seen arriving there now
        read("running", departure, at("late", VehicleStatus.STOPPED, "A"));
        read("running", now.minusSeconds(20), at("late", VehicleStatus.IN_TRANSIT, "B"));
        read("running", now, at("late", VehicleStatus.STOPPED, "B"));

        trips("running").get("/api/v2/trips/running").then().statusCode(200)
                .body("tripExternalId", contains("late"))
                .body("[0].status", equalTo("STOPPED"))
                .body("[0].currentStop", equalTo(1))
                .body("[0].delaySeconds", equalTo(300));
        trips("running").queryParam("stopExternalId", "B").get("/api/v2/trips/departures").then().statusCode(200)
                .body("tripExternalId", contains("late"))
                .body("[0].status", equalTo("EXPECTED"))
                .body("[0].plannedAt", equalTo(departure.plus(LENGTH.dividedBy(2)).toString()));
        trips("running").queryParam("stopExternalId", "A").get("/api/v2/trips/departures").then().statusCode(200).body("$", empty());
    }

    @Test
    void shouldGiveTheScoreOfADayThatIsOver() {
        LocalDate yesterday = LocalDate.now(MADRID).minusDays(1);
        Instant morning = yesterday.atTime(8, 0).atZone(MADRID).toInstant();
        String mapId = importMap("scored");
        importTimetable("scored", yesterday, morning.minus(Duration.ofHours(1)),
                aTrain("on-time", morning), aTrain("late", morning), aTrain("cancelled", morning), aTrain("unseen", morning));

        read("scored", morning, new TripCancelled("cancelled"));
        run("scored", "on-time", morning, Duration.ofMinutes(2));
        run("scored", "late", morning, Duration.ofMinutes(12));
        closeServiceDaysUseCase.execute(Instant.now());

        // 1 of the 3 known trains was on time, and 3 of the 4 planned ones ran: (33 + 75) / 2
        punctuality(mapId, yesterday).get("/api/v2/statistics/punctuality").then().statusCode(200)
                .body("whole.trips", equalTo(4))
                .body("whole.known", equalTo(3))
                .body("whole.cancelled", equalTo(1))
                .body("whole.onTimePercentage", equalTo(33))
                .body("whole.meanLateness", equalTo("PT12M"))
                .body("whole.servicePercentage", equalTo(75))
                .body("whole.reliability", equalTo(54));
        punctuality(mapId, yesterday).get("/api/v2/statistics/punctuality/lines").then().statusCode(200)
                .body("$", hasSize(1))
                .body("[0].whole.reliability", equalTo(54));
    }

    @Test
    void shouldNotGiveAScoreToAMapWhoseTrainsAreNotKnown() {
        LocalDate yesterday = LocalDate.now(MADRID).minusDays(1);
        String mapId = importMap("unknown");

        punctuality(mapId, yesterday).get("/api/v2/statistics/punctuality").then().statusCode(200)
                .body("whole.trips", equalTo(0))
                .body("whole.onTimePercentage", nullValue())
                .body("whole.reliability", nullValue());
    }

    @Test
    void shouldTellOnlyTheAdministratorsWhichSourceDoesNotArrive() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        var source = new FeedSource("a-provider", FeedKind.VEHICLE_POSITIONS);
        noteSourceReadingUseCase.execute(new NoteSourceReadingCommand(source, new SourceReading.Good(now.minusSeconds(60), null)));
        noteSourceReadingUseCase.execute(new NoteSourceReadingCommand(source, new SourceReading.Failed(now, SourceError.UNREACHABLE)));
        api().body(credentials("rider@trainfyre.test")).post("/api/v2/users").then().statusCode(201);

        api().get("/api/v2/sources").then().statusCode(401);
        as("rider@trainfyre.test").get("/api/v2/sources").then().statusCode(403);
        as(ADMIN).get("/api/v2/sources").then().statusCode(200)
                .body("find { it.provider == 'a-provider' }.lastReadAt", equalTo(now.minusSeconds(60).toString()))
                .body("find { it.provider == 'a-provider' }.lastErrorAt", equalTo(now.toString()))
                .body("find { it.provider == 'a-provider' }.lastError", equalTo("UNREACHABLE"));
    }

    /** @return the id of the map, which has a line that goes through A, B and C and comes back */
    private String importMap(String externalId) {
        reportNetworkMapUseCase.execute(aNetworkMapReported().withProvider(PROVIDER).withExternalId(externalId)
                .withLines(List.of(aLineWithStops("A", "B", "C"))).withStops(aStop("A"), aStop("B"), aStop("C")).build());

        return api().get("/api/v2/maps/sources/renfe/" + externalId).then().statusCode(200).extract().path("id");
    }

    private void importTimetable(String map, LocalDate serviceDate, Instant importedAt, ScheduledTrip... trips) {
        reportTimetableUseCase.execute(aTimetableReported().withProvider(PROVIDER).withMapExternalId(map).withLineExternalId(LINE)
                .withServiceDate(serviceDate).withImportedAt(importedAt).withTrips(List.of(trips)).build());
    }

    private static ScheduledTrip aTrain(String externalId, Instant departure) {
        return new ScheduledTrip(externalId, null, List.of(
                stopsAt("A", departure), stopsAt("B", departure.plus(LENGTH.dividedBy(2))), stopsAt("C", departure.plus(LENGTH))));
    }

    private static ScheduledCall stopsAt(String stop, Instant instant) {
        return new ScheduledCall(stop, instant, instant);
    }

    /** The train goes from the first stop to the last one, where it arrives with this delay. */
    private void run(String map, String train, Instant departure, Duration delay) {
        Instant arrival = departure.plus(LENGTH).plus(delay);

        read(map, departure, at(train, VehicleStatus.STOPPED, "A"));
        read(map, arrival.minusSeconds(20), at(train, VehicleStatus.IN_TRANSIT, "C"));
        read(map, arrival, at(train, VehicleStatus.STOPPED, "C"));
    }

    private void read(String map, Instant observedAt, TripReport report) {
        reportTripsUseCase.execute(new TripsReported(PROVIDER, map, observedAt, List.of(report)));
    }

    private static TripPosition at(String train, VehicleStatus status, String stop) {
        return new TripPosition(train, status, stop, null, null);
    }

    private RequestSpecification trips(String map) {
        return api().queryParam("provider", PROVIDER).queryParam("mapExternalId", map).queryParam("lineExternalId", LINE);
    }

    private RequestSpecification punctuality(String mapId, LocalDate day) {
        return api().queryParam("mapId", mapId).queryParam("granularity", "DAY").queryParam("date", day.toString());
    }

    private RequestSpecification as(String email) {
        String accessToken = api().body(credentials(email)).post("/api/v2/auth/login").then().statusCode(200).extract().path("accessToken");

        return api().auth().oauth2(accessToken);
    }

    private static String credentials(String email) {
        return "{\"email\": \"" + email + "\", \"password\": \"" + PASSWORD + "\"}";
    }

    private RequestSpecification api() {
        return given().port(port).contentType(ContentType.JSON);
    }
}
