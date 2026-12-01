package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web;

import es.codeurjc.students.trainfyre.common.Pageable;
import es.codeurjc.students.trainfyre.common.SliceResponse;
import es.codeurjc.students.trainfyre.network.application.port.in.CreateTransportMapUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.DeleteTransportMapUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.GetAllTransportMapsSlicedUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.GetTransportMapUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.UpdateTransportMapUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.command.CreateTransportMapCommand;
import es.codeurjc.students.trainfyre.network.application.port.in.command.DeleteTransportMapCommand;
import es.codeurjc.students.trainfyre.network.application.port.in.command.UpdateTransportMapCommand;
import es.codeurjc.students.trainfyre.network.application.port.in.query.GetAllTransportMapsSlicedQuery;
import es.codeurjc.students.trainfyre.network.application.port.in.query.GetTransportMapQuery;
import es.codeurjc.students.trainfyre.network.application.port.in.ref.MapRef;
import es.codeurjc.students.trainfyre.network.domain.DataSource;
import es.codeurjc.students.trainfyre.network.domain.DuplicateLineException;
import es.codeurjc.students.trainfyre.network.domain.HexColor;
import es.codeurjc.students.trainfyre.network.domain.Line;
import es.codeurjc.students.trainfyre.network.domain.LineColors;
import es.codeurjc.students.trainfyre.network.domain.LineId;
import es.codeurjc.students.trainfyre.network.domain.LineName;
import es.codeurjc.students.trainfyre.network.domain.LineType;
import es.codeurjc.students.trainfyre.network.domain.MapAlreadyExistsException;
import es.codeurjc.students.trainfyre.network.domain.MapId;
import es.codeurjc.students.trainfyre.network.domain.MapMetadata;
import es.codeurjc.students.trainfyre.network.domain.MapNotFoundException;
import es.codeurjc.students.trainfyre.network.domain.OutdatedUpdateException;
import es.codeurjc.students.trainfyre.network.domain.TransportMap;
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
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.net.URI;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TransportMapController.class)
@Import({
        NetworkExceptionHandler.class,
        SecurityConfiguration.class,
        JwtConfiguration.class,
        NimbusAccessTokenIssuer.class,
        AuthenticatedUserJwtConverter.class,
        TransportMapControllerIntegrationTest.FixedClockConfiguration.class
})
class TransportMapControllerIntegrationTest {

    private static final Instant NOW = Instant.now();
    private static final String MAP_ID_TEXT = "123e4567-e89b-12d3-a456-426614174000";
    private static final UUID MAP_ID = UUID.fromString(MAP_ID_TEXT);
    private static final String BASE_PATH = "/api/v2/maps";
    private static final String ID_PATH = BASE_PATH + "/" + MAP_ID_TEXT;
    private static final String SOURCE_PATH = BASE_PATH + "/sources/renfe/cercanias-madrid";
    private static final MapRef MAP_BY_ID = new MapRef.ById(MAP_ID);
    private static final MapRef MAP_BY_SOURCE = new MapRef.BySource(new DataSource("renfe", "cercanias-madrid"));
    private static final MapMetadata METADATA = new MapMetadata(new DataSource("renfe", "cercanias-madrid"),
            "Cercanías Madrid", ZoneId.of("Europe/Madrid"), "ES", URI.create("https://www.renfe.com"));
    private static final LineColors COLORS = new LineColors(new HexColor("FF0000"), new HexColor("000000"));
    private static final String METADATA_JSON = """
            {"provider": "renfe", "externalId": "cercanias-madrid", "name": "Cercanías Madrid",
             "timezone": "Europe/Madrid", "country": "ES", "website": "https://www.renfe.com"}""";
    private static final String CREATE_JSON = """
            {"metadata": %s,
             "lines": [{"externalId": "C1", "name": {"shortName": "C1", "longName": "Cercanías C1"}, "type": "RAIL"}]}
            """.formatted(METADATA_JSON);

    @TestConfiguration
    static class FixedClockConfiguration {

        @Bean
        @Primary
        Clock fixedClock() {
            return Clock.fixed(NOW, ZoneOffset.UTC);
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AccessTokenIssuer accessTokenIssuer;

    @MockitoBean
    private CreateTransportMapUseCase createTransportMapUseCase;

    @MockitoBean
    private GetTransportMapUseCase getTransportMapUseCase;

    @MockitoBean
    private GetAllTransportMapsSlicedUseCase getAllTransportMapsSlicedUseCase;

    @MockitoBean
    private UpdateTransportMapUseCase updateTransportMapUseCase;

    @MockitoBean
    private DeleteTransportMapUseCase deleteTransportMapUseCase;

    private String bearer(Role role) {
        var user = new AuthenticatedUser(UUID.randomUUID(), Set.of(role));
        return "Bearer " + accessTokenIssuer.issue(user).value();
    }

    private static TransportMap map() {
        Line line = Line.reconstitute(new LineId(1L), "c1", new LineName("C1", "Cercanías C1"), LineType.RAIL, COLORS);
        return TransportMap.reconstitute(new MapId(MAP_ID), 9L, METADATA, NOW, List.of(line));
    }

    private void verifyNoUseCaseWasCalled() {
        verifyNoInteractions(createTransportMapUseCase, getTransportMapUseCase, getAllTransportMapsSlicedUseCase,
                updateTransportMapUseCase, deleteTransportMapUseCase);
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    // ----- create

    @Test
    void shouldCreateMapAndAnswerWithItsIdAndLocationWhenAdminSendsValidRequest() throws Exception {
        when(createTransportMapUseCase.execute(any())).thenReturn(MAP_ID);

        mockMvc.perform(json(post(BASE_PATH), CREATE_JSON).header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN)))
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, endsWith(ID_PATH)))
                .andExpect(content().json("\"" + MAP_ID + "\""));

        ArgumentCaptor<CreateTransportMapCommand> captor = ArgumentCaptor.forClass(CreateTransportMapCommand.class);
        verify(createTransportMapUseCase).execute(captor.capture());
        CreateTransportMapCommand command = captor.getValue();
        assertThat(command.mapMetadata()).isEqualTo(METADATA);
        assertThat(command.lines()).extracting(Line::getExternalId).containsExactly("C1");
        assertThat(command.now()).isEqualTo(NOW);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidCreateBodies")
    void shouldAnswerBadRequestWithoutCreatingWhenBodyIsNotValid(String scenario, String body) throws Exception {
        mockMvc.perform(json(post(BASE_PATH), body).header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN)))
                .andExpect(status().isBadRequest());

        verifyNoUseCaseWasCalled();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("conflictingExceptions")
    void shouldAnswerConflictWhenCreatingFailsBecauseOfTheState(String scenario, RuntimeException exception)
            throws Exception {
        when(createTransportMapUseCase.execute(any())).thenThrow(exception);

        mockMvc.perform(json(post(BASE_PATH), CREATE_JSON).header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN)))
                .andExpect(status().isConflict());
    }

    // ----- read

    @ParameterizedTest(name = "{0}")
    @MethodSource("mapPaths")
    void shouldAnswerTheMapWithItsLinesWithoutVersionWhenAnonymousGetsIt(String scenario, String path, MapRef ref)
            throws Exception {
        when(getTransportMapUseCase.execute(any())).thenReturn(map());

        mockMvc.perform(get(path))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(MAP_ID.toString()))
                .andExpect(jsonPath("$.provider").value("renfe"))
                .andExpect(jsonPath("$.externalId").value("cercanias-madrid"))
                .andExpect(jsonPath("$.name").value("Cercanías Madrid"))
                .andExpect(jsonPath("$.timezone").value("Europe/Madrid"))
                .andExpect(jsonPath("$.country").value("ES"))
                .andExpect(jsonPath("$.website").value("https://www.renfe.com"))
                .andExpect(jsonPath("$.lastUpdatedAt").value(NOW.toString()))
                .andExpect(jsonPath("$.version").doesNotExist())
                .andExpect(jsonPath("$.lines[0].id").value(1))
                .andExpect(jsonPath("$.lines[0].externalId").value("c1"))
                .andExpect(jsonPath("$.lines[0].shortName").value("C1"))
                .andExpect(jsonPath("$.lines[0].longName").value("Cercanías C1"))
                .andExpect(jsonPath("$.lines[0].type").value("RAIL"))
                .andExpect(jsonPath("$.lines[0].color").value("FF0000"))
                .andExpect(jsonPath("$.lines[0].textColor").value("000000"));

        ArgumentCaptor<GetTransportMapQuery> captor = ArgumentCaptor.forClass(GetTransportMapQuery.class);
        verify(getTransportMapUseCase).execute(captor.capture());
        assertThat(captor.getValue().map()).isEqualTo(ref);
    }

    @Test
    void shouldAnswerTheMapWhenARegularUserGetsIt() throws Exception {
        when(getTransportMapUseCase.execute(any())).thenReturn(map());

        mockMvc.perform(get(ID_PATH).header(HttpHeaders.AUTHORIZATION, bearer(Role.USER)))
                .andExpect(status().isOk());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("mapPaths")
    void shouldAnswerNotFoundWhenTheMapDoesNotExist(String scenario, String path, MapRef ref) throws Exception {
        when(getTransportMapUseCase.execute(any())).thenThrow(new MapNotFoundException("no map"));

        mockMvc.perform(get(path))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("no map"));
    }

    @Test
    void shouldAnswerBadRequestWhenTheMapIdIsNotAUuid() throws Exception {
        mockMvc.perform(get(BASE_PATH + "/not-a-uuid"))
                .andExpect(status().isBadRequest());

        verifyNoUseCaseWasCalled();
    }

    // ----- slice

    @Test
    void shouldAnswerTheFirstSliceOfTwentyWithoutLinesWhenNoPageIsRequested() throws Exception {
        when(getAllTransportMapsSlicedUseCase.execute(any())).thenReturn(new SliceResponse<>(List.of(map()), 0, true));

        mockMvc.perform(get(BASE_PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.hasNext").value(true))
                .andExpect(jsonPath("$.content[0].id").value(MAP_ID.toString()))
                .andExpect(jsonPath("$.content[0].name").value("Cercanías Madrid"))
                .andExpect(jsonPath("$.content[0].lines").doesNotExist())
                .andExpect(jsonPath("$.content[0].version").doesNotExist());

        assertThat(capturedPageable()).isEqualTo(new Pageable(0, 20));
    }

    @ParameterizedTest(name = "page {0}, size {1}")
    @MethodSource("validPages")
    void shouldAskForTheRequestedPageAndSize(int page, int size) throws Exception {
        when(getAllTransportMapsSlicedUseCase.execute(any())).thenReturn(new SliceResponse<>(List.of(), page, false));

        mockMvc.perform(get(BASE_PATH).param("page", String.valueOf(page)).param("size", String.valueOf(size)))
                .andExpect(status().isOk());

        assertThat(capturedPageable()).isEqualTo(new Pageable(page, size));
    }

    @ParameterizedTest(name = "page {0}, size {1}")
    @MethodSource("invalidPages")
    void shouldAnswerBadRequestWhenPageOrSizeIsOutOfRange(int page, int size) throws Exception {
        mockMvc.perform(get(BASE_PATH).param("page", String.valueOf(page)).param("size", String.valueOf(size)))
                .andExpect(status().isBadRequest());

        verifyNoUseCaseWasCalled();
    }

    private Pageable capturedPageable() {
        ArgumentCaptor<GetAllTransportMapsSlicedQuery> captor =
                ArgumentCaptor.forClass(GetAllTransportMapsSlicedQuery.class);
        verify(getAllTransportMapsSlicedUseCase).execute(captor.capture());
        return captor.getValue().pageable();
    }

    // ----- update

    @ParameterizedTest(name = "{0}")
    @MethodSource("mapPaths")
    void shouldUpdateTheMetadataAndAnswerNoContentWhenAdminSendsValidRequest(String scenario, String path, MapRef ref)
            throws Exception {
        mockMvc.perform(json(put(path), METADATA_JSON).header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN)))
                .andExpect(status().isNoContent());

        ArgumentCaptor<UpdateTransportMapCommand> captor = ArgumentCaptor.forClass(UpdateTransportMapCommand.class);
        verify(updateTransportMapUseCase).execute(captor.capture());
        assertThat(captor.getValue().map()).isEqualTo(ref);
        assertThat(captor.getValue().mapMetadata()).isEqualTo(METADATA);
        assertThat(captor.getValue().now()).isEqualTo(NOW);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidMetadataBodies")
    void shouldAnswerBadRequestWithoutUpdatingWhenBodyIsNotValid(String scenario, String body) throws Exception {
        mockMvc.perform(json(put(ID_PATH), body).header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN)))
                .andExpect(status().isBadRequest());

        verifyNoUseCaseWasCalled();
    }

    @Test
    void shouldAnswerNotFoundWhenUpdatingAMapThatDoesNotExist() throws Exception {
        when(updateTransportMapUseCase.execute(any())).thenThrow(new MapNotFoundException("no map"));

        mockMvc.perform(json(put(ID_PATH), METADATA_JSON).header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN)))
                .andExpect(status().isNotFound());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("conflictingExceptions")
    void shouldAnswerConflictWhenUpdatingFailsBecauseOfTheState(String scenario, RuntimeException exception)
            throws Exception {
        when(updateTransportMapUseCase.execute(any())).thenThrow(exception);

        mockMvc.perform(json(put(ID_PATH), METADATA_JSON).header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN)))
                .andExpect(status().isConflict());
    }

    // ----- delete

    @ParameterizedTest(name = "{0}")
    @MethodSource("mapPaths")
    void shouldDeleteTheMapAndAnswerNoContentWhenAdminDeletesIt(String scenario, String path, MapRef ref)
            throws Exception {
        mockMvc.perform(delete(path).header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN)))
                .andExpect(status().isNoContent());

        ArgumentCaptor<DeleteTransportMapCommand> captor = ArgumentCaptor.forClass(DeleteTransportMapCommand.class);
        verify(deleteTransportMapUseCase).execute(captor.capture());
        assertThat(captor.getValue().map()).isEqualTo(ref);
    }

    @Test
    void shouldAnswerNotFoundWhenDeletingAMapThatDoesNotExist() throws Exception {
        when(deleteTransportMapUseCase.execute(any())).thenThrow(new MapNotFoundException("no map"));

        mockMvc.perform(delete(ID_PATH).header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN)))
                .andExpect(status().isNotFound());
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

    @ParameterizedTest
    @ValueSource(strings = {BASE_PATH, ID_PATH, SOURCE_PATH})
    void shouldAnswerUnauthorizedWhenTheTokenIsInvalid(String path) throws Exception {
        mockMvc.perform(get(path).header(HttpHeaders.AUTHORIZATION, "Bearer not-a-token"))
                .andExpect(status().isUnauthorized());
    }

    // ----- providers

    private static Stream<Arguments> mapPaths() {
        return Stream.of(
                Arguments.of("by id", ID_PATH, MAP_BY_ID),
                Arguments.of("by source", SOURCE_PATH, MAP_BY_SOURCE)
        );
    }

    private static Stream<Arguments> invalidCreateBodies() {
        return Stream.of(
                Arguments.of("without metadata", "{\"lines\": []}"),
                Arguments.of("blank name", CREATE_JSON.replace("\"Cercanías Madrid\"", "\" \"")),
                Arguments.of("line without name", CREATE_JSON.replace("\"name\": {\"shortName\": \"C1\", "
                        + "\"longName\": \"Cercanías C1\"}, ", "")),
                Arguments.of("unknown timezone", CREATE_JSON.replace("Europe/Madrid", "Mars/Olympus")),
                Arguments.of("unknown line type", CREATE_JSON.replace("RAIL", "SPACESHIP")),
                Arguments.of("country that is not an ISO code", CREATE_JSON.replace("\"ES\"", "\"ZZ\"")),
                Arguments.of("malformed json", "{\"metadata\": ")
        );
    }

    private static Stream<Arguments> invalidMetadataBodies() {
        return Stream.of(
                Arguments.of("blank provider", METADATA_JSON.replace("\"renfe\"", "\" \"")),
                Arguments.of("external id with a slash", METADATA_JSON.replace("cercanias-madrid", "a/b")),
                Arguments.of("unknown timezone", METADATA_JSON.replace("Europe/Madrid", "Mars/Olympus")),
                Arguments.of("website that is not a url", METADATA_JSON.replace("https://www.renfe.com", "renfe"))
        );
    }

    private static Stream<Arguments> conflictingExceptions() {
        return Stream.of(
                Arguments.of("map already exists", new MapAlreadyExistsException("exists")),
                Arguments.of("duplicate line", new DuplicateLineException("duplicate")),
                Arguments.of("update before the last update", new OutdatedUpdateException("outdated"))
        );
    }

    private static Stream<Arguments> validPages() {
        return Stream.of(Arguments.of(0, 1), Arguments.of(3, 50), Arguments.of(0, 100));
    }

    private static Stream<Arguments> invalidPages() {
        return Stream.of(Arguments.of(-1, 20), Arguments.of(0, 0), Arguments.of(0, -5), Arguments.of(0, 101));
    }

    private static Stream<Arguments> writeRequests() {
        return Stream.of(
                Arguments.of("create", json(post(BASE_PATH), CREATE_JSON)),
                Arguments.of("update by id", json(put(ID_PATH), METADATA_JSON)),
                Arguments.of("update by source", json(put(SOURCE_PATH), METADATA_JSON)),
                Arguments.of("delete by id", delete(ID_PATH)),
                Arguments.of("delete by source", delete(SOURCE_PATH))
        );
    }
}
