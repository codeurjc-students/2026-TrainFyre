package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web;

import es.codeurjc.students.trainfyre.network.application.port.in.ClearLineGeometryUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.CreateLineUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.command.ClearLineGeometryCommand;
import es.codeurjc.students.trainfyre.network.application.port.in.DeleteLineUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.GetAllLinesUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.GetLineUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.UpdateLineUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.command.CreateLineCommand;
import es.codeurjc.students.trainfyre.network.application.port.in.command.DeleteLineCommand;
import es.codeurjc.students.trainfyre.network.application.port.in.command.UpdateLineCommand;
import es.codeurjc.students.trainfyre.network.application.port.in.query.GetAllLinesQuery;
import es.codeurjc.students.trainfyre.network.application.port.in.query.GetLineQuery;
import es.codeurjc.students.trainfyre.network.domain.LineRef;
import es.codeurjc.students.trainfyre.network.application.port.in.ref.MapRef;
import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.network.domain.DuplicateLineException;
import es.codeurjc.students.trainfyre.network.domain.GeoPoint;
import es.codeurjc.students.trainfyre.network.domain.HexColor;
import es.codeurjc.students.trainfyre.network.domain.LineGeometry;
import es.codeurjc.students.trainfyre.network.domain.LinePath;
import es.codeurjc.students.trainfyre.network.domain.Line;
import es.codeurjc.students.trainfyre.network.domain.LineData;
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
import org.junit.jupiter.params.provider.CsvSource;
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

import static org.hamcrest.Matchers.containsString;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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

    @Test
    void shouldLetTheClientInDevelopmentUpdateALineFromItsOwnOrigin() throws Exception {
        mockMvc.perform(options("/api/v2/maps/sources/renfe/10/lines/external/C1")
                        .header(HttpHeaders.ORIGIN, "http://localhost:5173")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "PATCH"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS, containsString("PATCH")));
    }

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
    private static final String MULTI_LINE_STRING_JSON =
            "{\"type\": \"MultiLineString\", \"coordinates\": [[[-3.7, 40.4], [-3.6, 40.5]]]}";
    private static final LineGeometry GEOMETRY = new LineGeometry(List.of(
            new LinePath(List.of(new GeoPoint(40.4, -3.7), new GeoPoint(40.5, -3.6)))));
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

    @MockitoBean
    private ClearLineGeometryUseCase clearLineGeometryUseCase;

    private String bearer(Role role) {
        var user = new AuthenticatedUser(UUID.randomUUID(), Set.of(role));
        return "Bearer " + accessTokenIssuer.issue(user, Instant.now()).value();
    }

    private static Line line(long id, String externalId, String shortName) {
        return Line.reconstitute(new LineId(id), externalId, new LineData(new LineName(shortName, "Long " + shortName), LineType.RAIL, COLORS));
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private void verifyNoUseCaseWasCalled() {
        verifyNoInteractions(createLineUseCase, getAllLinesUseCase, getLineUseCase, updateLineUseCase,
                deleteLineUseCase, clearLineGeometryUseCase);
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

    @ParameterizedTest(name = "{0} in {1}")
    @CsvSource({
            "/lines, application/yaml",
            "/lines, application/hal+json",
            "/lines/external/C1, application/yaml",
            "/lines/external/C1, application/hal+json"
    })
    void shouldAnswerTheLinesOnlyInJson(String path, String format) throws Exception {
        mockMvc.perform(get(MAP_BY_ID_PATH + path).header(HttpHeaders.ACCEPT, format)).andExpect(status().isNotAcceptable());

        verifyNoInteractions(getAllLinesUseCase, getLineUseCase);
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

    // ----- geometry

    @ParameterizedTest(name = "{0}")
    @MethodSource("linePaths")
    void shouldAnswerTheLineAsAGeoJsonFeatureWhenAnonymousGetsItsGeometry(String scenario, String path, MapRef map, LineRef line)
            throws Exception {
        when(getLineUseCase.execute(any())).thenReturn(lineWithGeometry());

        mockMvc.perform(get(path + "/geometry"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/geo+json"))
                .andExpect(jsonPath("$.type").value("Feature"))
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.properties.externalId").value("c1"))
                .andExpect(jsonPath("$.properties.color").value("FF0000"))
                .andExpect(jsonPath("$.geometry.type").value("MultiLineString"))
                .andExpect(jsonPath("$.geometry.coordinates[0][0][0]").value(-3.7))
                .andExpect(jsonPath("$.geometry.coordinates[0][0][1]").value(40.4));

        ArgumentCaptor<GetLineQuery> captor = ArgumentCaptor.forClass(GetLineQuery.class);
        verify(getLineUseCase).execute(captor.capture());
        assertThat(captor.getValue().map()).isEqualTo(map);
        assertThat(captor.getValue().line()).isEqualTo(line);
    }

    @Test
    void shouldAnswerNotFoundWhenTheLineHasNoGeometry() throws Exception {
        when(getLineUseCase.execute(any())).thenReturn(line(5, "c1", "C1"));

        mockMvc.perform(get(MAP_BY_ID_PATH + "/lines/5/geometry"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("line c1 has no geometry"));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("notFoundExceptions")
    void shouldAnswerNotFoundWhenTheMapOrTheLineOfTheGeometryDoesNotExist(String scenario, RuntimeException exception)
            throws Exception {
        when(getLineUseCase.execute(any())).thenThrow(exception);

        mockMvc.perform(get(MAP_BY_ID_PATH + "/lines/5/geometry")).andExpect(status().isNotFound());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("linePaths")
    void shouldSetTheGeometryAndAnswerNoContentWhenAdminSendsAGeoJsonGeometry(String scenario, String path, MapRef map, LineRef line)
            throws Exception {
        mockMvc.perform(json(put(path + "/geometry"), MULTI_LINE_STRING_JSON).header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN)))
                .andExpect(status().isNoContent());

        ArgumentCaptor<UpdateLineCommand> captor = ArgumentCaptor.forClass(UpdateLineCommand.class);
        verify(updateLineUseCase).execute(captor.capture());
        assertThat(captor.getValue().map()).isEqualTo(map);
        assertThat(captor.getValue().line()).isEqualTo(line);
        assertThat(captor.getValue().changes()).isEqualTo(new LineChanges(null, null, null, GEOMETRY));
        assertThat(captor.getValue().now()).isEqualTo(NOW);
    }

    @Test
    void shouldAcceptALineStringAsAGeometryWithOnePath() throws Exception {
        String body = "{\"type\": \"LineString\", \"coordinates\": [[-3.7, 40.4], [-3.6, 40.5]]}";

        mockMvc.perform(json(put(MAP_BY_ID_PATH + "/lines/5/geometry"), body).header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN)))
                .andExpect(status().isNoContent());

        ArgumentCaptor<UpdateLineCommand> captor = ArgumentCaptor.forClass(UpdateLineCommand.class);
        verify(updateLineUseCase).execute(captor.capture());
        assertThat(captor.getValue().changes().geometry()).isEqualTo(GEOMETRY);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidGeometryBodies")
    void shouldAnswerBadRequestWithoutSettingTheGeometryWhenBodyIsNotValid(String scenario, String body) throws Exception {
        mockMvc.perform(json(put(MAP_BY_ID_PATH + "/lines/5/geometry"), body).header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN)))
                .andExpect(status().isBadRequest());

        verifyNoUseCaseWasCalled();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("updateAndDeleteFailures")
    void shouldAnswerTheStatusOfTheFailureWhenChangingTheGeometryFails(String scenario, RuntimeException exception, int status)
            throws Exception {
        when(updateLineUseCase.execute(any())).thenThrow(exception);
        when(clearLineGeometryUseCase.execute(any())).thenThrow(exception);

        mockMvc.perform(json(put(MAP_BY_ID_PATH + "/lines/5/geometry"), MULTI_LINE_STRING_JSON)
                        .header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN)))
                .andExpect(status().is(status));
        mockMvc.perform(delete(MAP_BY_ID_PATH + "/lines/5/geometry").header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN)))
                .andExpect(status().is(status));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("linePaths")
    void shouldClearTheGeometryAndAnswerNoContentWhenAdminDeletesIt(String scenario, String path, MapRef map, LineRef line)
            throws Exception {
        mockMvc.perform(delete(path + "/geometry").header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN)))
                .andExpect(status().isNoContent());

        ArgumentCaptor<ClearLineGeometryCommand> captor = ArgumentCaptor.forClass(ClearLineGeometryCommand.class);
        verify(clearLineGeometryUseCase).execute(captor.capture());
        assertThat(captor.getValue().map()).isEqualTo(map);
        assertThat(captor.getValue().line()).isEqualTo(line);
        assertThat(captor.getValue().now()).isEqualTo(NOW);
    }

    private static Line lineWithGeometry() {
        return Line.reconstitute(new LineId(5L), "c1", new LineData(new LineName("C1", "Long C1"), LineType.RAIL, COLORS, GEOMETRY, null));
    }

    private static Stream<Arguments> invalidGeometryBodies() {
        return Stream.of(
                Arguments.of("without type", "{\"coordinates\": [[[-3.7, 40.4], [-3.6, 40.5]]]}"),
                Arguments.of("without coordinates", "{\"type\": \"MultiLineString\"}"),
                Arguments.of("unsupported type", "{\"type\": \"Point\", \"coordinates\": [-3.7, 40.4]}"),
                Arguments.of("path with one point", "{\"type\": \"LineString\", \"coordinates\": [[-3.7, 40.4]]}"),
                Arguments.of("coordinates that are not numbers", "{\"type\": \"LineString\", \"coordinates\": [[\"a\", \"b\"], [\"c\", \"d\"]]}"),
                Arguments.of("latitude out of range", "{\"type\": \"LineString\", \"coordinates\": [[-3.7, 95.0], [-3.6, 40.5]]}"),
                Arguments.of("malformed json", "{\"type\": "));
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
                Arguments.of("delete by external id", delete(MAP_BY_SOURCE_PATH + "/lines/external/c1")),
                Arguments.of("set geometry", json(put(MAP_BY_ID_PATH + "/lines/5/geometry"), MULTI_LINE_STRING_JSON)),
                Arguments.of("set geometry by external id", json(put(MAP_BY_SOURCE_PATH + "/lines/external/c1/geometry"), MULTI_LINE_STRING_JSON)),
                Arguments.of("clear geometry", delete(MAP_BY_ID_PATH + "/lines/5/geometry")),
                Arguments.of("clear geometry by external id", delete(MAP_BY_SOURCE_PATH + "/lines/external/c1/geometry"))
        );
    }
}
