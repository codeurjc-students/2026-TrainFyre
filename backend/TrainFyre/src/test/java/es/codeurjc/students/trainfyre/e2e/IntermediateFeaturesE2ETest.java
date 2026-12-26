package es.codeurjc.students.trainfyre.e2e;

import com.icegreen.greenmail.junit5.GreenMailExtension;
import com.icegreen.greenmail.util.GreenMailUtil;
import com.icegreen.greenmail.util.ServerSetupTest;
import es.codeurjc.students.trainfyre.statistics.application.port.in.RunStatisticsCycleUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.RunStatisticsCycleCommand;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.notNullValue;

/**
 * The features of version 0.2 from the HTTP request to the database and the mail server. The application starts as in
 * production: Liquibase creates the schema on an empty PostgreSQL and the administrator comes from the configuration.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.liquibase.enabled=true",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.mail.port=3025",
        "trainfyre.admin.email=" + IntermediateFeaturesE2ETest.ADMIN,
        "trainfyre.admin.password=" + IntermediateFeaturesE2ETest.PASSWORD
})
@Import(IntermediateFeaturesE2ETest.PostgresConfig.class)
class IntermediateFeaturesE2ETest {

    static final String ADMIN = "admin@trainfyre.test";
    static final String PASSWORD = "a-long-password";

    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");
    private static final long MAIL_TIMEOUT_MILLIS = Duration.ofSeconds(15).toMillis();
    private static final Pattern TOKEN = Pattern.compile("/(?:confirmar-correo|nueva-contrasena)\\?token=([\\w-]+)");

    @TestConfiguration(proxyBeanMethods = false)
    static class PostgresConfig {

        @Bean
        @ServiceConnection
        PostgreSQLContainer postgres() {
            return new PostgreSQLContainer("postgres:18-alpine");
        }
    }

    @RegisterExtension
    static final GreenMailExtension smtp = new GreenMailExtension(ServerSetupTest.SMTP);

    @LocalServerPort
    private int port;

    @Autowired
    private RunStatisticsCycleUseCase runStatisticsCycleUseCase;

    @Test
    void shouldTellOnlyItsVersionSoADeploymentCanBeChecked() {
        api().get("/actuator/info").then()
                .statusCode(200)
                .body("version", matchesPattern("\\d+\\.\\d+\\.\\d+(-SNAPSHOT)?"))
                .body("size()", equalTo(1));
    }

    @Test
    void shouldLetAnAdministratorManageAMapAndEveryoneSeeEachChangeAtOnce() {
        String admin = signIn(ADMIN);
        createMap(admin, "managed");
        String line = "/api/v2/maps/sources/renfe/managed/lines/external/C1";
        api().get("/api/v2/maps/sources/renfe/managed").then().statusCode(200).body("lines[0].longName", equalTo("First name"));

        as(admin).body("{\"name\": {\"shortName\": \"C1\", \"longName\": \"Second name\"}}").patch(line).then().statusCode(204);
        as(admin).body("{\"type\": \"MultiLineString\", \"coordinates\": [[[-3.7, 40.4], [-3.6, 40.5]]]}")
                .put(line + "/geometry").then().statusCode(204);

        api().get("/api/v2/maps/sources/renfe/managed").then().statusCode(200).body("lines[0].longName", equalTo("Second name"));
        api().get("/api/v2/maps/sources/renfe/managed/geometry").then().statusCode(200)
                .body("features[0].geometry.coordinates[0]", hasSize(2));

        as(admin).delete("/api/v2/maps/sources/renfe/managed").then().statusCode(204);
        api().get("/api/v2/maps/sources/renfe/managed").then().statusCode(404);
    }

    @Test
    void shouldShowTheStatisticsOfADayOnceItIsOver() {
        String admin = signIn(ADMIN);
        String mapId = createMap(admin, "counted");
        LocalDate yesterday = LocalDate.now(MADRID).minusDays(1);
        createIncidence(admin, "counted", yesterday.atTime(12, 0).atZone(MADRID).toInstant());

        runStatisticsCycleUseCase.execute(new RunStatisticsCycleCommand(Instant.now()));

        api().queryParam("mapId", mapId).queryParam("granularity", "DAY").queryParam("date", yesterday.toString())
                .get("/api/v2/statistics").then().statusCode(200)
                .body("metrics.incidenceCount", equalTo(1))
                .body("metrics.countByCause.TECHNICAL_PROBLEM", equalTo(1))
                .body("metrics.countByStartHour[12]", equalTo(1))
                .body("metrics.totalDuration", equalTo("PT1H"));
        api().queryParam("mapId", mapId).queryParam("granularity", "DAY").queryParam("date", yesterday.toString())
                .get("/api/v2/statistics/lines").then().statusCode(200)
                .body("lineId", contains(notNullValue()))
                .body("metrics.incidenceCount", contains(1));
    }

    @Test
    void shouldEmailTheAlertsOfARiderOnlyOnceTheAddressIsConfirmed() throws Exception {
        String admin = signIn(ADMIN);
        createMap(admin, "followed");
        long lineId = api().get("/api/v2/maps/sources/renfe/followed/lines/external/C1").then().extract().jsonPath().getLong("id");
        String rider = register("rider@trainfyre.test");
        assertThat(smtp.waitForIncomingEmail(MAIL_TIMEOUT_MILLIS, 1)).isTrue();
        String token = tokenOf(GreenMailUtil.getBody(smtp.getReceivedMessages()[0]));
        as(rider).body(subscriptionTo(lineId)).put("/api/v2/users/me").then().statusCode(204);

        api().body("{\"token\": \"" + token + "\"}").post("/api/v2/users/email-confirmation").then().statusCode(204);
        createIncidence(admin, "followed", Instant.now().plus(Duration.ofMinutes(10)));

        as(rider).get("/api/v2/users/me").then().statusCode(200)
                .body("emailConfirmed", equalTo(true))
                .body("alertSubscriptions[0].lines", hasItem((int) lineId));
        assertThat(smtp.waitForIncomingEmail(MAIL_TIMEOUT_MILLIS, 2)).isTrue();
        assertThat(smtp.getReceivedMessages()[1].getSubject()).isEqualTo("Nueva incidencia en C1: Broken train");
        assertThat(smtp.getReceivedMessages()[1].getAllRecipients()[0]).hasToString("rider@trainfyre.test");
    }

    @Test
    void shouldTellTheAddressOfWhatIsCreatedSoItCanBeReadThere() {
        String incidence = createIncidence(signIn(ADMIN), "anywhere", Instant.now());
        String user = api().body(credentials("located@trainfyre.test")).post("/api/v2/users")
                .then().statusCode(201).extract().header("Location");

        as(signIn(ADMIN)).get(incidence).then().statusCode(200).body("description.name", equalTo("Broken train"));
        as(signIn("located@trainfyre.test")).get(user).then().statusCode(200).body("email", equalTo("located@trainfyre.test"));
    }

    @Test
    void shouldRejectAConfirmationLinkThatWasNeverSentAndARepeatedAddress() {
        register("repeated@trainfyre.test");

        api().body("{\"token\": \"invented\"}").post("/api/v2/users/email-confirmation").then().statusCode(400);
        api().body(credentials("repeated@trainfyre.test")).post("/api/v2/users").then().statusCode(409);
    }

    @Test
    void shouldLetWhoeverForgotThePasswordChooseAnotherWhichEndsTheSessionsThatWereOpen() throws Exception {
        String email = "forgetful@trainfyre.test";
        String session = register(email);
        String renewed = as(session).post("/api/v2/auth/refresh").then().statusCode(200).extract().path("accessToken");
        assertThat(smtp.waitForIncomingEmail(MAIL_TIMEOUT_MILLIS, 1)).isTrue();

        api().body("{\"email\": \"" + email + "\"}").post("/api/v2/auth/password-recovery").then().statusCode(202);
        assertThat(smtp.waitForIncomingEmail(MAIL_TIMEOUT_MILLIS, 2)).isTrue();
        String reset = "{\"token\": \"" + tokenOf(GreenMailUtil.getBody(smtp.getReceivedMessages()[1]))
                + "\", \"password\": \"another-long-password\"}";
        // A session only knows the second it began: the password has to change in a later one.
        Thread.sleep(Duration.ofSeconds(1));
        api().body(reset).post("/api/v2/auth/password-reset").then().statusCode(204);

        api().body(reset).post("/api/v2/auth/password-reset").then().statusCode(400);
        as(renewed).post("/api/v2/auth/refresh").then().statusCode(401);
        api().body(credentials(email)).post("/api/v2/auth/login").then().statusCode(401);
        api().body(credentials(email).replace(PASSWORD, "another-long-password")).post("/api/v2/auth/login")
                .then().statusCode(200);
    }

    private String createMap(String admin, String externalId) {
        return as(admin).body("""
                {"metadata": {"provider": "renfe", "externalId": "%s", "name": "Cercanías", "timezone": "Europe/Madrid"},
                 "lines": [{"externalId": "C1", "name": {"shortName": "C1", "longName": "First name"}, "type": "RAIL"}]}
                """.formatted(externalId))
                .post("/api/v2/maps").then().statusCode(201).extract().as(String.class);
    }

    /** @return the address of the incidence */
    private String createIncidence(String admin, String mapExternalId, Instant start) {
        return as(admin).body("""
                {"affectedNetwork": {"provider": "renfe", "mapExternalId": "%s", "lineExternalIds": ["C1"]},
                 "occurrence": {"timestamp": "%s", "duration": "PT1H"},
                 "description": {"name": "Broken train", "summary": "A train is broken"},
                 "classification": {"severity": "MODERATE", "cause": "TECHNICAL_PROBLEM"}}
                """.formatted(mapExternalId, start))
                .post("/api/v2/incidences").then().statusCode(201).extract().header("Location");
    }

    private static String subscriptionTo(long lineId) {
        return """
                {"alertSubscriptionListToAdd": [{"lines": [%d], "startTime": "00:00", "endTime": "23:59", "zone": "Europe/Madrid",
                  "daysOfTheWeek": ["MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY"],
                  "expiration": "%s"}]}
                """.formatted(lineId, Instant.now().plus(Duration.ofDays(30)));
    }

    private static String tokenOf(String email) {
        Matcher link = TOKEN.matcher(email.replace("=3D", "=").replace("=\r\n", ""));
        assertThat(link.find()).as("the email has a link").isTrue();
        return link.group(1);
    }

    private String register(String email) {
        api().body(credentials(email)).post("/api/v2/users").then().statusCode(201);
        return signIn(email);
    }

    private String signIn(String email) {
        return api().body(credentials(email)).post("/api/v2/auth/login").then().statusCode(200).extract().path("accessToken");
    }

    private static String credentials(String email) {
        return "{\"email\": \"" + email + "\", \"password\": \"" + PASSWORD + "\"}";
    }

    private RequestSpecification api() {
        return given().port(port).contentType(ContentType.JSON);
    }

    private RequestSpecification as(String accessToken) {
        return api().auth().oauth2(accessToken);
    }
}
