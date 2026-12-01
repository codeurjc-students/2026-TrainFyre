package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web;

import es.codeurjc.students.trainfyre.network.application.port.in.CreateLineUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.DeleteLineUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.GetAllLinesUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.GetLineUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.UpdateLineUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.command.CreateLineCommand;
import es.codeurjc.students.trainfyre.network.application.port.in.command.DeleteLineCommand;
import es.codeurjc.students.trainfyre.network.application.port.in.command.UpdateLineCommand;
import es.codeurjc.students.trainfyre.network.application.port.in.query.GetAllLinesQuery;
import es.codeurjc.students.trainfyre.network.application.port.in.query.GetLineQuery;
import es.codeurjc.students.trainfyre.network.application.port.in.ref.LineRef;
import es.codeurjc.students.trainfyre.network.application.port.in.ref.MapRef;
import es.codeurjc.students.trainfyre.network.domain.DataSource;
import es.codeurjc.students.trainfyre.network.domain.DuplicateLineException;
import es.codeurjc.students.trainfyre.network.domain.HexColor;
import es.codeurjc.students.trainfyre.network.domain.Line;
import es.codeurjc.students.trainfyre.network.domain.LineChanges;
import es.codeurjc.students.trainfyre.network.domain.LineColors;
import es.codeurjc.students.trainfyre.network.domain.LineId;
import es.codeurjc.students.trainfyre.network.domain.LineName;
import es.codeurjc.students.trainfyre.network.domain.LineNotFoundException;
import es.codeurjc.students.trainfyre.network.domain.LineType;
import es.codeurjc.students.trainfyre.network.domain.MapNotFoundException;
import es.codeurjc.students.trainfyre.network.domain.OutdatedUpdateException;
import es.codeurjc.students.trainfyre.security.domain.AccessTokenIssuer;
import es.codeurjc.students.trainfyre.security.domain.AuthenticatedUser;
import es.codeurjc.students.trainfyre.security.domain.Role;
import es.codeurjc.students.trainfyre.security.infrastructure.adapter.in.jwt.AuthenticatedUserJwtConverter;
import es.codeurjc.students.trainfyre.security.infrastructure.adapter.out.jwt.NimbusAccessTokenIssuer;
import es.codeurjc.students.trainfyre.security.infrastructure.config.JwtConfiguration;
import es.codeurjc.students.trainfyre.security.infrastructure.config.SecurityConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(LineController.class)
@Import({
        NetworkExceptionHandler.class,
        SecurityConfiguration.class,
        JwtConfiguration.class,
        NimbusAccessTokenIssuer.class,
        AuthenticatedUserJwtConverter.class,
        FixedClockConfiguration.class
})
class LineControllerIntegrationTest {

    private static final Instant NOW = FixedClockConfiguration.NOW;
    private static final String MAP_ID_TEXT = "123e4567-e89b-12d3-a456-426614174000";
    private static final String BASE_PATH = "/api/v2/maps";
    private static final String MAP_BY_ID_PATH = BASE_PATH + "/" + MAP_ID_TEXT;
    private static final String MAP_BY_SOURCE_PATH = BASE_PATH + "/sources/renfe/cercanias-madrid";
    private static final MapRef MAP_BY_ID = new MapRef.ById(UUID.fromString(MAP_ID_TEXT));
    private static final MapRef MAP_BY_SOURCE = new MapRef.BySource(new DataSource("renfe", "cercanias-madrid"));
    private static final LineRef LINE_BY_ID = new LineRef.ById(new LineId(5L));
    private static final LineRef LINE_BY_EXTERNAL_ID = new LineRef.ByExternalId("c1");
    private static final LineColors COLORS = new LineColors(new HexColor("FF0000"), new HexColor("000000"));
    private static final String LINE_JSON = """
            {"externalId": "C1", "name": {"shortName": "C1", "longName": "Cercanías C1"}, "type": "RAIL"}""";
    private static final String UPDATE_JSON = """
            {"name": {"shortName": "C1", "longName": "Cercanías C1"}, "type": "METRO",
             "colors": {"color": "#00ff00", "textColor": "FFFFFF"}}""";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AccessTokenIssuer accessTokenIssuer;

    @MockitoBean
    private CreateLineUseCase createLineUseCase;

    @MockitoBean
    private GetAllLinesUseCase getAllLinesUseCase;

    @MockitoBean
    private GetLineUseCase getLineUseCase;

    @MockitoBean
    private UpdateLineUseCase updateLineUseCase;

    @MockitoBean
    private DeleteLineUseCase deleteLineUseCase;

    private String bearer(Role role) {
        var user = new AuthenticatedUser(UUID.randomUUID(), Set.of(role));
        return "Bearer " + accessTokenIssuer.issue(user).value();
    }

    private static Line line(long id, String externalId, String shortName) {
        return Line.reconstitute(new LineId(id), externalId, new LineName(shortName, "Long " + shortName),
                LineType.RAIL, COLORS);
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private void verifyNoUseCaseWasCalled() {
        verifyNoInteractions(createLineUseCase, getAllLinesUseCase, getLineUseCase, updateLineUseCase,
                deleteLineUseCase);
    }

    // ----- list

    @ParameterizedTest(name = "{0}")
    @MethodSource("mapPaths")
    void shouldAnswerTheLinesInNaturalOrderWhenAnonymousListsThem(String scenario, String mapPath, MapRef map)
            throws Exception {
        when(getAllLinesUseCase.execute(any())).thenReturn(List.of(line(2, "b", "C10"), line(1, "a", "C2")));

        mockMvc.perform(get(mapPath + "/lines"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].shortName").value("C2"))
                .andExpect(jsonPath("$[1].shortName").value("C10"))
                .andExpect(jsonPath("$[0].color").value("FF0000"));

        ArgumentCaptor<GetAllLinesQuery> captor = ArgumentCaptor.forClass(GetAllLinesQuery.class);
        verify(getAllLinesUseCase).execute(captor.capture());
        assertThat(captor.getValue().map()).isEqualTo(map);
    }

    @Test
    void shouldAnswerNotFoundWhenListingTheLinesOfAMapThatDoesNotExist() throws Exception {
        when(getAllLinesUseCase.execute(any())).thenThrow(new MapNotFoundException("no map"));

        mockMvc.perform(get(MAP_BY_ID_PATH + "/lines"))
                .andExpect(status().isNotFound());
    }

    // ----- create

    @ParameterizedTest(name = "{0}")
    @MethodSource("mapPaths")
    void shouldCreateTheLineAndAnswerWithItsLocationWhenAdminSendsValidRequest(String scenario, String mapPath,
                                                                              MapRef map) throws Exception {
        mockMvc.perform(json(post(mapPath + "/lines"), LINE_JSON).header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN)))
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, endsWith(mapPath + "/lines/external/C1")));

        ArgumentCaptor<CreateLineCommand> captor = ArgumentCaptor.forClass(CreateLineCommand.class);
        verify(createLineUseCase).execute(captor.capture());
        CreateLineCommand command = captor.getValue();
        assertThat(command.map()).isEqualTo(map);
        assertThat(command.externalId()).isEqualTo("C1");
        assertThat(command.name()).isEqualTo(new LineName("C1", "Cercanías C1"));
        assertThat(command.type()).isEqualTo(LineType.RAIL);
        assertThat(command.colors()).isNull();
        assertThat(command.now()).isEqualTo(NOW);
    }

    @Test
    void shouldCreateTheLineWithTheGivenColorsAndLocateItByItsStrippedExternalId() throws Exception {
        String body = """
                {"externalId": " C 1 ", "name": {"shortName": "C1"}, "type": "BUS",
                 "colors": {"color": "#ff0000", "textColor": "000000"}}""";

        mockMvc.perform(json(post(MAP_BY_ID_PATH + "/lines"), body).header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN)))
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, endsWith("/lines/external/C%201")));

        ArgumentCaptor<CreateLineCommand> captor = ArgumentCaptor.forClass(CreateLineCommand.class);
        verify(createLineUseCase).execute(captor.capture());
        assertThat(captor.getValue().colors()).isEqualTo(COLORS);
        assertThat(captor.getValue().name()).isEqualTo(new LineName("C1", "C1"));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidLineBodies")
    void shouldAnswerBadRequestWithoutCreatingWhenBodyIsNotValid(String scenario, String body) throws Exception {
        mockMvc.perform(json(post(MAP_BY_ID_PATH + "/lines"), body).header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN)))
                .andExpect(status().isBadRequest());

        verifyNoUseCaseWasCalled();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("createFailures")
    void shouldAnswerTheStatusOfTheFailureWhenCreatingTheLineFails(String scenario, RuntimeException exception,
                                                                   int status) throws Exception {
        when(createLineUseCase.execute(any())).thenThrow(exception);

        mockMvc.perform(json(post(MAP_BY_ID_PATH + "/lines"), LINE_JSON).header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN)))
                .andExpect(status().is(status));
    }

    // ----- read

    @ParameterizedTest(name = "{0}")
    @MethodSource("linePaths")
    void shouldAnswerTheLineWhenAnonymousGetsIt(String scenario, String path, MapRef map, LineRef line)
            throws Exception {
        when(getLineUseCase.execute(any())).thenReturn(line(5, "c1", "C1"));

        mockMvc.perform(get(path))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.externalId").value("c1"))
                .andExpect(jsonPath("$.shortName").value("C1"))
                .andExpect(jsonPath("$.longName").value("Long C1"))
                .andExpect(jsonPath("$.type").value("RAIL"))
                .andExpect(jsonPath("$.color").value("FF0000"))
                .andExpect(jsonPath("$.textColor").value("000000"));

        ArgumentCaptor<GetLineQuery> captor = ArgumentCaptor.forClass(GetLineQuery.class);
        verify(getLineUseCase).execute(captor.capture());
        assertThat(captor.getValue().map()).isEqualTo(map);
        assertThat(captor.getValue().line()).isEqualTo(line);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("notFoundExceptions")
    void shouldAnswerNotFoundWhenTheMapOrTheLineDoesNotExist(String scenario, RuntimeException exception)
            throws Exception {
        when(getLineUseCase.execute(any())).thenThrow(exception);

        mockMvc.perform(get(MAP_BY_ID_PATH + "/lines/5"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value(exception.getMessage()));
    }

    @Test
    void shouldAnswerBadRequestWhenTheLineIdIsNotANumber() throws Exception {
        mockMvc.perform(get(MAP_BY_ID_PATH + "/lines/not-a-number"))
                .andExpect(status().isBadRequest());

        verifyNoUseCaseWasCalled();
    }

    // ----- update

    @ParameterizedTest(name = "{0}")
    @MethodSource("linePaths")
    void shouldUpdateTheLineAndAnswerNoContentWhenAdminSendsValidRequest(String scenario, String path, MapRef map,
                                                                        LineRef line) throws Exception {
        mockMvc.perform(json(patch(path), UPDATE_JSON).header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN)))
                .andExpect(status().isNoContent());

        ArgumentCaptor<UpdateLineCommand> captor = ArgumentCaptor.forClass(UpdateLineCommand.class);
        verify(updateLineUseCase).execute(captor.capture());
        UpdateLineCommand command = captor.getValue();
        assertThat(command.map()).isEqualTo(map);
        assertThat(command.line()).isEqualTo(line);
        assertThat(command.changes()).isEqualTo(new LineChanges(new LineName("C1", "Cercanías C1"), LineType.METRO,
                new LineColors(new HexColor("00FF00"), new HexColor("FFFFFF"))));
        assertThat(command.now()).isEqualTo(NOW);
    }

    @Test
    void shouldUpdateOnlyTheChangesThatAreSent() throws Exception {
        mockMvc.perform(json(patch(MAP_BY_ID_PATH + "/lines/5"), "{\"type\": \"TRAM\"}")
                        .header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN)))
                .andExpect(status().isNoContent());

        ArgumentCaptor<UpdateLineCommand> captor = ArgumentCaptor.forClass(UpdateLineCommand.class);
        verify(updateLineUseCase).execute(captor.capture());
        assertThat(captor.getValue().changes()).isEqualTo(new LineChanges(null, LineType.TRAM, null));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidUpdateBodies")
    void shouldAnswerBadRequestWithoutUpdatingWhenBodyIsNotValid(String scenario, String body) throws Exception {
        mockMvc.perform(json(patch(MAP_BY_ID_PATH + "/lines/5"), body).header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN)))
                .andExpect(status().isBadRequest());

        verifyNoUseCaseWasCalled();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("updateAndDeleteFailures")
    void shouldAnswerTheStatusOfTheFailureWhenUpdatingTheLineFails(String scenario, RuntimeException exception,
                                                                   int status) throws Exception {
        when(updateLineUseCase.execute(any())).thenThrow(exception);

        mockMvc.perform(json(patch(MAP_BY_ID_PATH + "/lines/5"), UPDATE_JSON)
                        .header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN)))
                .andExpect(status().is(status));
    }

    // ----- delete

    @ParameterizedTest(name = "{0}")
    @MethodSource("linePaths")
    void shouldDeleteTheLineAndAnswerNoContentWhenAdminDeletesIt(String scenario, String path, MapRef map,
                                                                LineRef line) throws Exception {
        mockMvc.perform(delete(path).header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN)))
                .andExpect(status().isNoContent());

        ArgumentCaptor<DeleteLineCommand> captor = ArgumentCaptor.forClass(DeleteLineCommand.class);
        verify(deleteLineUseCase).execute(captor.capture());
        assertThat(captor.getValue().map()).isEqualTo(map);
        assertThat(captor.getValue().line()).isEqualTo(line);
        assertThat(captor.getValue().now()).isEqualTo(NOW);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("updateAndDeleteFailures")
    void shouldAnswerTheStatusOfTheFailureWhenDeletingTheLineFails(String scenario, RuntimeException exception,
                                                                   int status) throws Exception {
        when(deleteLineUseCase.execute(any())).thenThrow(exception);

        mockMvc.perform(delete(MAP_BY_ID_PATH + "/lines/5").header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN)))
                .andExpect(status().is(status));
    }

    // ----- security

    @ParameterizedTest(name = "{0}")
    @MethodSource("writeRequests")
    void shouldAnswerUnauthorizedWhenAnonymousTriesToWrite(String scenario, MockHttpServletRequestBuilder request)
            throws Exception {
        mockMvc.perform(request).andExpect(status().isUnauthorized());

        verifyNoUseCaseWasCalled();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("writeRequests")
    void shouldAnswerForbiddenWhenARegularUserTriesToWrite(String scenario, MockHttpServletRequestBuilder request)
            throws Exception {
        mockMvc.perform(request.header(HttpHeaders.AUTHORIZATION, bearer(Role.USER)))
                .andExpect(status().isForbidden());

        verifyNoUseCaseWasCalled();
    }

    // ----- providers

    private static Stream<Arguments> mapPaths() {
        return Stream.of(
                Arguments.of("map by id", MAP_BY_ID_PATH, MAP_BY_ID),
                Arguments.of("map by source", MAP_BY_SOURCE_PATH, MAP_BY_SOURCE)
        );
    }

    private static Stream<Arguments> linePaths() {
        return Stream.of(
                Arguments.of("map by id, line by id", MAP_BY_ID_PATH + "/lines/5", MAP_BY_ID, LINE_BY_ID),
                Arguments.of("map by id, line by external id", MAP_BY_ID_PATH + "/lines/external/c1", MAP_BY_ID,
                        LINE_BY_EXTERNAL_ID),
                Arguments.of("map by source, line by id", MAP_BY_SOURCE_PATH + "/lines/5", MAP_BY_SOURCE, LINE_BY_ID),
                Arguments.of("map by source, line by external id", MAP_BY_SOURCE_PATH + "/lines/external/c1",
                        MAP_BY_SOURCE, LINE_BY_EXTERNAL_ID)
        );
    }

    private static Stream<Arguments> invalidLineBodies() {
        return Stream.of(
                Arguments.of("blank external id", LINE_JSON.replace("\"C1\", \"name\"", "\" \", \"name\"")),
                Arguments.of("external id with a slash", LINE_JSON.replace("\"C1\", \"name\"", "\"C/1\", \"name\"")),
                Arguments.of("without name", LINE_JSON.replace("\"name\": {\"shortName\": \"C1\", "
                        + "\"longName\": \"Cercanías C1\"}, ", "")),
                Arguments.of("name without any text", LINE_JSON.replace("\"shortName\": \"C1\", \"longName\": "
                        + "\"Cercanías C1\"", "\"shortName\": \" \"")),
                Arguments.of("without type", LINE_JSON.replace(", \"type\": \"RAIL\"", "")),
                Arguments.of("unknown type", LINE_JSON.replace("RAIL", "SPACESHIP")),
                Arguments.of("invalid color", LINE_JSON.replace("}, \"type\"",
                        "}, \"colors\": {\"color\": \"red\", \"textColor\": \"000000\"}, \"type\"")),
                Arguments.of("malformed json", "{\"externalId\": ")
        );
    }

    private static Stream<Arguments> invalidUpdateBodies() {
        return Stream.of(
                Arguments.of("without any change", "{}"),
                Arguments.of("invalid color", "{\"colors\": {\"color\": \"red\", \"textColor\": \"000000\"}}"),
                Arguments.of("colors with only one color", "{\"colors\": {\"color\": \"FF0000\"}}"),
                Arguments.of("name without any text", "{\"name\": {\"shortName\": \" \", \"longName\": \"\"}}"),
                Arguments.of("unknown type", "{\"type\": \"SPACESHIP\"}")
        );
    }

    private static Stream<Arguments> notFoundExceptions() {
        return Stream.of(
                Arguments.of("map not found", new MapNotFoundException("no map")),
                Arguments.of("line not found", new LineNotFoundException("no line"))
        );
    }

    private static Stream<Arguments> createFailures() {
        return Stream.of(
                Arguments.of("map not found", new MapNotFoundException("no map"), 404),
                Arguments.of("duplicate line", new DuplicateLineException("duplicate"), 409),
                Arguments.of("update before the last update", new OutdatedUpdateException("outdated"), 409)
        );
    }

    private static Stream<Arguments> updateAndDeleteFailures() {
        return Stream.of(
                Arguments.of("map not found", new MapNotFoundException("no map"), 404),
                Arguments.of("line not found", new LineNotFoundException("no line"), 404),
                Arguments.of("update before the last update", new OutdatedUpdateException("outdated"), 409)
        );
    }

    private static Stream<Arguments> writeRequests() {
        return Stream.of(
                Arguments.of("create", json(post(MAP_BY_ID_PATH + "/lines"), LINE_JSON)),
                Arguments.of("create by source", json(post(MAP_BY_SOURCE_PATH + "/lines"), LINE_JSON)),
                Arguments.of("update", json(patch(MAP_BY_ID_PATH + "/lines/5"), UPDATE_JSON)),
                Arguments.of("update by external id", json(patch(MAP_BY_ID_PATH + "/lines/external/c1"), UPDATE_JSON)),
                Arguments.of("delete", delete(MAP_BY_ID_PATH + "/lines/5")),
                Arguments.of("delete by external id", delete(MAP_BY_SOURCE_PATH + "/lines/external/c1"))
        );
    }
}
