package es.codeurjc.students.trainfyre.statistics.E2E;

import es.codeurjc.students.trainfyre.PostgresTestConfiguration;
import es.codeurjc.students.trainfyre.common.domain.Occurrence;
import es.codeurjc.students.trainfyre.security.TestAccessTokens;
import es.codeurjc.students.trainfyre.security.domain.AccessTokenIssuer;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.CreateIncidenceCommand;
import es.codeurjc.students.trainfyre.statistics.domain.AffectedNetwork;
import es.codeurjc.students.trainfyre.statistics.domain.Cause;
import es.codeurjc.students.trainfyre.statistics.domain.Classification;
import es.codeurjc.students.trainfyre.statistics.domain.Description;
import es.codeurjc.students.trainfyre.statistics.domain.Severity;
import es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.response.IncidenceCreatedResponse;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.jpa.hibernate.ddl-auto=create-drop"
)
@Import(PostgresTestConfiguration.class)
class IncidencePostgreE2ETest {

    @LocalServerPort
    int port;

    @Autowired
    JsonMapper objectMapper;

    @Autowired
    AccessTokenIssuer accessTokenIssuer;

    @Autowired
    JdbcTemplate jdbcTemplate;

    private final List<UUID> createdIds = new ArrayList<>();

    @AfterEach
    void cleanUp() {
        for (UUID id : createdIds) {
            jdbcTemplate.update("DELETE FROM incidence WHERE id = ?", id);
        }
        createdIds.clear();
    }

    @Test
    void shouldCreateIncidence() throws Exception {
        UUID id = createIncidence("Avería", "Interrupción del servicio");

        assertThat(id).isNotNull();

        given()
                .port(port)
                .header("Authorization", TestAccessTokens.bearerForRandomAdmin(accessTokenIssuer))
                .when()
                .get("/api/v2/incidences/{id}", id)
                .then()
                .statusCode(200)
                .body("description.name", equalTo("Avería"))
                .body("description.summary", equalTo("Interrupción del servicio"));
    }

    @Test
    void shouldServeThePageOfAnIncidenceWithItsOwnTitleAndEscapedTexts() throws Exception {
        UUID id = createIncidence("Avería <b>grave</b>", "Interrupción del servicio");

        given().port(port).accept(ContentType.HTML)
                .when().get("/incidencias/{id}", id)
                .then().statusCode(200).contentType(ContentType.HTML)
                .body(containsString("Avería &lt;b&gt;grave&lt;/b&gt; · TrainFyre</title>"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/no-existe", "/no-existe.txt", "/incidencias/00000000-0000-0000-0000-000000000009"})
    void shouldShowThePageOfTheClientWithNotFoundWhenABrowserAsksForSomethingThatDoesNotExist(String path) {
        given().port(port).accept(ContentType.HTML)
                .when().get(path)
                .then().statusCode(404).contentType(ContentType.HTML)
                .body(containsString("<title>Página no encontrada · TrainFyre</title>"))
                .body(containsString("<div id=\"root\">"));
    }

    @Test
    void shouldGetIncidenceById() throws Exception {
        UUID id = createIncidence("Avería", "Interrupción del servicio");

        given()
                .port(port)
                .header("Authorization", TestAccessTokens.bearerForRandomAdmin(accessTokenIssuer))
                .when()
                .get("/api/v2/incidences/{id}", id)
                .then()
                .statusCode(200)
                .body("description.name", equalTo("Avería"))
                .body("description.summary", equalTo("Interrupción del servicio"))
                .body("classification.severity", equalTo("MODERATE"))
                .body("classification.cause", equalTo("WEATHER"));
    }


    @Test
    void shouldUpdateIncidence() throws Exception {
        UUID id = createIncidence("Avería", "Interrupción del servicio");

        updateDescription(id, "Avería actualizada", "Servicio restablecido");

        given()
                .port(port)
                .header("Authorization", TestAccessTokens.bearerForRandomAdmin(accessTokenIssuer))
                .when()
                .get("/api/v2/incidences/{id}", id)
                .then()
                .statusCode(200)
                .body("description.name", equalTo("Avería actualizada"))
                .body("description.summary", equalTo("Servicio restablecido"));
    }

    @Test
    void shouldListIncidencesWithPagination() throws Exception {
        UUID firstId = createIncidence("Primera incidencia", "Primer resumen");
        UUID secondId = createIncidence("Segunda incidencia", "Segundo resumen");

        JsonNode firstPage = listPage(0, 1);
        JsonNode secondPage = listPage(1, 1);

        assertThat(firstPage.path("page").asInt()).isZero();
        assertThat(firstPage.path("size").asInt()).isEqualTo(1);
        assertThat(firstPage.path("totalElements").asInt()).isEqualTo(2);
        assertThat(firstPage.path("content").size()).isEqualTo(1);

        assertThat(secondPage.path("page").asInt()).isEqualTo(1);
        assertThat(secondPage.path("size").asInt()).isEqualTo(1);
        assertThat(secondPage.path("totalElements").asInt()).isEqualTo(2);
        assertThat(secondPage.path("content").size()).isEqualTo(1);

        assertThat(List.of(
                firstPage.path("content").get(0).path("id").asText(),
                secondPage.path("content").get(0).path("id").asText()
        )).containsExactlyInAnyOrder(
                firstId.toString(),
                secondId.toString()
        );
    }

    @Test
    void shouldListOnlyTheIncidencesOfAMapOrTheCurrentOnesForAnyone() throws Exception {
        ZonedDateTime now = ZonedDateTime.now();
        UUID current = createIncidence("renfe", now.minusHours(1));
        UUID ended = createIncidence("renfe", now.minusDays(1));
        UUID upcoming = createIncidence("renfe", now.plusDays(1));
        UUID ofAnotherProvider = createIncidence("emt-madrid", now.minusHours(1));

        assertThat(idsOf(Map.of("provider", "renfe", "mapExternalId", "map-1"))).containsExactlyInAnyOrder(current, ended, upcoming);
        assertThat(idsOf(Map.of("current", true))).containsExactlyInAnyOrder(current, ofAnotherProvider);
        assertThat(idsOf(Map.of("provider", "renfe", "mapExternalId", "map-1", "current", true))).containsExactly(current);
        assertThat(idsOf(Map.of("provider", "renfe", "mapExternalId", "another"))).isEmpty();
    }

    @Test
    void shouldPaginateTheFilteredIncidencesWithoutRepeatingAnyAndCountOnlyThem() throws Exception {
        ZonedDateTime start = ZonedDateTime.now().minusHours(1);
        List<UUID> ofTheMap = List.of(createIncidence("renfe", start), createIncidence("renfe", start), createIncidence("renfe", start));
        createIncidence("emt-madrid", start);

        List<UUID> read = new ArrayList<>();
        for (int page = 0; page < 3; page++) {
            JsonNode answer = list(Map.of("provider", "renfe", "mapExternalId", "map-1", "page", page, "size", 1));
            assertThat(answer.path("totalElements").asInt()).isEqualTo(3);
            read.addAll(idsOf(answer));
        }

        assertThat(read).containsExactlyInAnyOrderElementsOf(ofTheMap);
    }

    @Test
    void shouldDeleteIncidence() throws Exception {
        UUID id = createIncidence("Incidencia a borrar", "Resumen");

        given()
                .port(port)
                .header("Authorization", TestAccessTokens.bearerForRandomAdmin(accessTokenIssuer))
                .queryParam("page", 0)
                .queryParam("size", 10)
                .when()
                .get("/api/v2/incidences")
                .then()
                .statusCode(200)
                .body("content.id", hasItem(id.toString()));

        deleteIncidence(id);

        given()
                .port(port)
                .header("Authorization", TestAccessTokens.bearerForRandomAdmin(accessTokenIssuer))
                .queryParam("page", 0)
                .queryParam("size", 10)
                .when()
                .get("/api/v2/incidences")
                .then()
                .statusCode(200)
                .body("content.id", not(hasItem(id.toString())));
    }

    @Test
    void shouldCompleteCreateReadUpdateListAndDeleteFlow() throws Exception {
        UUID id = createIncidence("Avería", "Interrupción del servicio");

        given()
                .port(port)
                .header("Authorization", TestAccessTokens.bearerForRandomAdmin(accessTokenIssuer))
                .when()
                .get("/api/v2/incidences/{id}", id)
                .then()
                .statusCode(200)
                .body("description.name", equalTo("Avería"));

        updateDescription(id, "Avería actualizada", "Servicio restablecido");

        given()
                .port(port)
                .header("Authorization", TestAccessTokens.bearerForRandomAdmin(accessTokenIssuer))
                .when()
                .get("/api/v2/incidences/{id}", id)
                .then()
                .statusCode(200)
                .body("description.name", equalTo("Avería actualizada"))
                .body("description.summary", equalTo("Servicio restablecido"));

        given()
                .port(port)
                .header("Authorization", TestAccessTokens.bearerForRandomAdmin(accessTokenIssuer))
                .queryParam("page", 0)
                .queryParam("size", 10)
                .when()
                .get("/api/v2/incidences")
                .then()
                .statusCode(200)
                .body("content.id", hasItem(id.toString()));

        deleteIncidence(id);

        given()
                .port(port)
                .header("Authorization", TestAccessTokens.bearerForRandomAdmin(accessTokenIssuer))
                .queryParam("page", 0)
                .queryParam("size", 10)
                .when()
                .get("/api/v2/incidences")
                .then()
                .statusCode(200)
                .body("content.id", not(hasItem(id.toString())));
    }

    /** An incidence of two hours in the map of that name of the provider. */
    private UUID createIncidence(String provider, ZonedDateTime start) throws Exception {
        return create(provider, new Occurrence(start, Duration.ofHours(2)), new Description("Avería", "Interrupción del servicio"));
    }

    private UUID createIncidence(String name, String summary) throws Exception {
        return create(
                "renfe",
                new Occurrence(ZonedDateTime.parse("2026-09-30T10:00:00Z"), Duration.ofMinutes(5)),
                new Description(name, summary)
        );
    }

    private UUID create(String provider, Occurrence occurrence, Description description) throws Exception {
        CreateIncidenceCommand command = new CreateIncidenceCommand(
                new AffectedNetwork(provider, "map-1", List.of("line-2", "line-3")),
                occurrence,
                description,
                new Classification(Severity.MODERATE, Cause.WEATHER)
        );

        String response = given()
                .port(port)
                .header("Authorization", TestAccessTokens.bearerForRandomAdmin(accessTokenIssuer))
                .contentType(ContentType.JSON)
                .body(objectMapper.writeValueAsString(command))
                .when()
                .post("/api/v2/incidences")
                .then()
                .statusCode(201)
                .extract().asString();

        UUID id = objectMapper.readValue(response, IncidenceCreatedResponse.class).id();
        createdIds.add(id);
        return id;
    }

    private void updateDescription(UUID id, String name, String summary)
            throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "description", new Description(name, summary)
        ));

        given()
                .port(port)
                .header("Authorization", TestAccessTokens.bearerForRandomAdmin(accessTokenIssuer))
                .contentType(ContentType.JSON)
                .body(body)
                .when()
                .put("/api/v2/incidences/{id}", id)
                .then()
                .statusCode(204);
    }

    private void deleteIncidence(UUID id) throws Exception {
        given()
                .port(port)
                .header("Authorization", TestAccessTokens.bearerForRandomAdmin(accessTokenIssuer))
                .when()
                .delete("/api/v2/incidences/{id}", id)
                .then()
                .statusCode(204);
    }

    private JsonNode listPage(int page, int size) {
        return list(Map.of("page", page, "size", size));
    }

    private List<UUID> idsOf(Map<String, ?> parameters) {
        return idsOf(list(parameters));
    }

    private static List<UUID> idsOf(JsonNode page) {
        return page.path("content").valueStream().map(incidence -> UUID.fromString(incidence.path("id").asString())).toList();
    }

    /** The list as anyone sees it, without signing in. */
    private JsonNode list(Map<String, ?> parameters) {
        String response = given()
                .port(port)
                .queryParams(parameters)
                .when()
                .get("/api/v2/incidences")
                .then()
                .statusCode(200)
                .extract().asString();

        return objectMapper.readTree(response);
    }
}
