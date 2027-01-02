package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web;

import es.codeurjc.students.trainfyre.common.Pageable;
import es.codeurjc.students.trainfyre.common.SliceResponse;
import es.codeurjc.students.trainfyre.network.application.port.in.CreateTransportMapUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.DeleteTransportMapUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.GetAllTransportMapsSlicedUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.GetTransportMapUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.ClearMapBoundsUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.UpdateMapBoundsUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.UpdateTransportMapUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.command.ClearMapBoundsCommand;
import es.codeurjc.students.trainfyre.network.application.port.in.command.UpdateMapBoundsCommand;
import es.codeurjc.students.trainfyre.network.application.port.in.command.CreateTransportMapCommand;
import es.codeurjc.students.trainfyre.network.application.port.in.command.DeleteTransportMapCommand;
import es.codeurjc.students.trainfyre.network.application.port.in.command.UpdateTransportMapCommand;
import es.codeurjc.students.trainfyre.network.application.port.in.query.GetAllTransportMapsSlicedQuery;
import es.codeurjc.students.trainfyre.network.application.port.in.query.GetTransportMapQuery;
import es.codeurjc.students.trainfyre.network.application.port.in.ref.MapRef;
import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.network.domain.DuplicateLineException;
import es.codeurjc.students.trainfyre.network.domain.HexColor;
import es.codeurjc.students.trainfyre.network.domain.Line;
import es.codeurjc.students.trainfyre.network.domain.LineData;
import es.codeurjc.students.trainfyre.network.domain.GeoPoint;
import es.codeurjc.students.trainfyre.network.domain.LineColors;
import es.codeurjc.students.trainfyre.network.domain.LineGeometry;
import es.codeurjc.students.trainfyre.network.domain.LinePath;
import es.codeurjc.students.trainfyre.network.domain.MapBounds;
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
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.net.URI;
import java.time.Instant;
import java.time.ZoneId;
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
        FixedClockConfiguration.class
})
class TransportMapControllerIntegrationTest {

    private static final Instant NOW = FixedClockConfiguration.NOW;
    private static final String MAP_ID_TEXT = "123e4567-e89b-12d3-a456-426614174000";
    private static final UUID MAP_ID = UUID.fromString(MAP_ID_TEXT);
    private static final String BASE_PATH = "/api/v2/maps";
    private static final String ID_PATH = BASE_PATH + "/" + MAP_ID_TEXT;
    private static final String SOURCE_PATH = BASE_PATH + "/sources/renfe/cercanias-madrid";
    private static final MapRef MAP_BY_ID = new MapRef.ById(MAP_ID);
    private static final String BOUNDS_JSON = "{\"south\": 40.2, \"west\": -3.9, \"north\": 40.6, \"east\": -3.5}";
    private static final MapBounds BOUNDS = new MapBounds(new GeoPoint(40.2, -3.9), new GeoPoint(40.6, -3.5));
    private static final LineGeometry GEOMETRY = new LineGeometry(List.of(
            new LinePath(List.of(new GeoPoint(40.4, -3.7), new GeoPoint(40.5, -3.6)))));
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

    @MockitoBean
    private UpdateMapBoundsUseCase updateMapBoundsUseCase;

    @MockitoBean
    private ClearMapBoundsUseCase clearMapBoundsUseCase;

    private String bearer(Role role) {
        var user = new AuthenticatedUser(UUID.randomUUID(), Set.of(role));
        return "Bearer " + accessTokenIssuer.issue(user, Instant.now()).value();
    }

    private static TransportMap map() {
        Line line = Line.reconstitute(new LineId(1L), "c1", new LineData(new LineName("C1", "Cercanías C1"), LineType.RAIL, COLORS));
        return TransportMap.reconstitute(new MapId(MAP_ID), 9L, METADATA, NOW, List.of(line));
    }

    private void verifyNoUseCaseWasCalled() {
        verifyNoInteractions(createTransportMapUseCase, getTransportMapUseCase, getAllTransportMapsSlicedUseCase,
                updateTransportMapUseCase, deleteTransportMapUseCase, updateMapBoundsUseCase, clearMapBoundsUseCase);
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

    @ParameterizedTest(name = "{0} in {1}")
    @CsvSource({
            BASE_PATH + ", application/yaml",
            BASE_PATH + ", application/hal+json",
            ID_PATH + ", application/yaml",
            ID_PATH + ", application/hal+json"
    })
    void shouldAnswerTheMapsOnlyInJson(String path, String format) throws Exception {
        mockMvc.perform(get(path).header(HttpHeaders.ACCEPT, format)).andExpect(status().isNotAcceptable());

        verifyNoInteractions(getAllTransportMapsSlicedUseCase, getTransportMapUseCase);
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

        assertThat(capturedSliceQuery()).isEqualTo(new GetAllTransportMapsSlicedQuery(new Pageable(0, 20), Set.of()));
    }

    @ParameterizedTest(name = "page {0}, size {1}")
    @MethodSource("validPages")
    void shouldAskForTheRequestedPageAndSize(int page, int size) throws Exception {
        when(getAllTransportMapsSlicedUseCase.execute(any())).thenReturn(new SliceResponse<>(List.of(), page, false));

        mockMvc.perform(get(BASE_PATH).param("page", String.valueOf(page)).param("size", String.valueOf(size)))
                .andExpect(status().isOk());

        assertThat(capturedSliceQuery().pageable()).isEqualTo(new Pageable(page, size));
    }

    @Test
    void shouldAskOnlyForTheMapsOfTheRequestedLines() throws Exception {
        when(getAllTransportMapsSlicedUseCase.execute(any())).thenReturn(new SliceResponse<>(List.of(), 0, false));

        mockMvc.perform(get(BASE_PATH).param("lineId", "1", "2")).andExpect(status().isOk());

        assertThat(capturedSliceQuery().lines()).containsExactlyInAnyOrder(new LineId(1L), new LineId(2L));
    }

    @ParameterizedTest(name = "lineId {0}")
    @ValueSource(strings = {"C1", "1,,2"})
    void shouldAnswerBadRequestWhenTheIdOfALineIsNotANumber(String lineId) throws Exception {
        mockMvc.perform(get(BASE_PATH).param("lineId", lineId)).andExpect(status().isBadRequest());

        verifyNoUseCaseWasCalled();
    }

    @ParameterizedTest(name = "page {0}, size {1}")
    @MethodSource("invalidPages")
    void shouldAnswerBadRequestWhenPageOrSizeIsOutOfRange(int page, int size) throws Exception {
        mockMvc.perform(get(BASE_PATH).param("page", String.valueOf(page)).param("size", String.valueOf(size)))
                .andExpect(status().isBadRequest());

        verifyNoUseCaseWasCalled();
    }

    private GetAllTransportMapsSlicedQuery capturedSliceQuery() {
        ArgumentCaptor<GetAllTransportMapsSlicedQuery> captor =
                ArgumentCaptor.forClass(GetAllTransportMapsSlicedQuery.class);
        verify(getAllTransportMapsSlicedUseCase).execute(captor.capture());
        return captor.getValue();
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

    // ----- bounds and geometry

    @ParameterizedTest(name = "{0}")
    @MethodSource("mapPaths")
    void shouldSetTheBoundsAndAnswerNoContentWhenAdminSendsThemWithTheNamedEdges(String scenario, String path, MapRef ref)
            throws Exception {
        mockMvc.perform(json(put(path + "/bounds"), BOUNDS_JSON).header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN)))
                .andExpect(status().isNoContent());

        ArgumentCaptor<UpdateMapBoundsCommand> captor = ArgumentCaptor.forClass(UpdateMapBoundsCommand.class);
        verify(updateMapBoundsUseCase).execute(captor.capture());
        assertThat(captor.getValue().map()).isEqualTo(ref);
        assertThat(captor.getValue().bounds()).isEqualTo(BOUNDS);
        assertThat(captor.getValue().now()).isEqualTo(NOW);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidBoundsBodies")
    void shouldAnswerBadRequestWithoutUpdatingTheBoundsWhenBodyIsNotValid(String scenario, String body) throws Exception {
        mockMvc.perform(json(put(ID_PATH + "/bounds"), body).header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN)))
                .andExpect(status().isBadRequest());

        verifyNoUseCaseWasCalled();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("boundsFailures")
    void shouldAnswerTheStatusOfTheFailureWhenChangingTheBoundsFails(String scenario, RuntimeException exception, int status)
            throws Exception {
        when(updateMapBoundsUseCase.execute(any())).thenThrow(exception);
        when(clearMapBoundsUseCase.execute(any())).thenThrow(exception);

        mockMvc.perform(json(put(ID_PATH + "/bounds"), BOUNDS_JSON).header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN)))
                .andExpect(status().is(status));
        mockMvc.perform(delete(ID_PATH + "/bounds").header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN)))
                .andExpect(status().is(status));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("mapPaths")
    void shouldClearTheBoundsAndAnswerNoContentWhenAdminDeletesThem(String scenario, String path, MapRef ref) throws Exception {
        mockMvc.perform(delete(path + "/bounds").header(HttpHeaders.AUTHORIZATION, bearer(Role.ADMIN)))
                .andExpect(status().isNoContent());

        ArgumentCaptor<ClearMapBoundsCommand> captor = ArgumentCaptor.forClass(ClearMapBoundsCommand.class);
        verify(clearMapBoundsUseCase).execute(captor.capture());
        assertThat(captor.getValue().map()).isEqualTo(ref);
        assertThat(captor.getValue().now()).isEqualTo(NOW);
    }

    @Test
    void shouldAnswerTheBoundsByEdgeNameAndWhetherEachLineHasGeometryWhenAnonymousGetsTheMap() throws Exception {
        when(getTransportMapUseCase.execute(any())).thenReturn(mapWithBoundsAndGeometry());

        mockMvc.perform(get(ID_PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bounds.south").value(40.2))
                .andExpect(jsonPath("$.bounds.west").value(-3.9))
                .andExpect(jsonPath("$.bounds.north").value(40.6))
                .andExpect(jsonPath("$.bounds.east").value(-3.5))
                .andExpect(jsonPath("$.lines[0].hasGeometry").value(true))
                .andExpect(jsonPath("$.lines[1].hasGeometry").value(false))
                .andExpect(jsonPath("$.lines[0].geometry").doesNotExist());
    }

    @Test
    void shouldAnswerNullBoundsAndNoGeometryWhenTheMapHasNone() throws Exception {
        when(getTransportMapUseCase.execute(any())).thenReturn(map());

        mockMvc.perform(get(ID_PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bounds").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.lines[0].hasGeometry").value(false));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("mapPaths")
    void shouldAnswerAGeoJsonFeatureCollectionWithTheLinesThatHaveGeometryWhenAnonymousGetsIt(String scenario, String path, MapRef ref)
            throws Exception {
        when(getTransportMapUseCase.execute(any())).thenReturn(mapWithBoundsAndGeometry());

        mockMvc.perform(get(path + "/geometry"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/geo+json"))
                .andExpect(jsonPath("$.type").value("FeatureCollection"))
                .andExpect(jsonPath("$.features.length()").value(1))
                .andExpect(jsonPath("$.features[0].type").value("Feature"))
                .andExpect(jsonPath("$.features[0].properties.externalId").value("c1"))
                .andExpect(jsonPath("$.features[0].geometry.type").value("MultiLineString"))
                .andExpect(jsonPath("$.features[0].geometry.coordinates[0][0][0]").value(-3.7))
                .andExpect(jsonPath("$.features[0].geometry.coordinates[0][0][1]").value(40.4));

        ArgumentCaptor<GetTransportMapQuery> captor = ArgumentCaptor.forClass(GetTransportMapQuery.class);
        verify(getTransportMapUseCase).execute(captor.capture());
        assertThat(captor.getValue().map()).isEqualTo(ref);
    }

    @Test
    void shouldAnswerNotFoundWhenTheMapOfTheGeometryDoesNotExist() throws Exception {
        when(getTransportMapUseCase.execute(any())).thenThrow(new MapNotFoundException("no map"));

        mockMvc.perform(get(ID_PATH + "/geometry")).andExpect(status().isNotFound());
    }

    private static TransportMap mapWithBoundsAndGeometry() {
        Line withGeometry = Line.reconstitute(new LineId(1L), "c1", new LineData(new LineName("C1", "Cercanías C1"), LineType.RAIL, COLORS, GEOMETRY, null));
        Line withoutGeometry = Line.reconstitute(new LineId(2L), "c2", new LineData(new LineName("C2", "Cercanías C2"), LineType.RAIL, COLORS));

        return TransportMap.reconstitute(new MapId(MAP_ID), 9L, METADATA, BOUNDS, NOW, List.of(withGeometry, withoutGeometry));
    }

    private static Stream<Arguments> invalidBoundsBodies() {
        return Stream.of(
                Arguments.of("without edges", "{}"),
                Arguments.of("an edge missing", "{\"south\": 40.2, \"west\": -3.9, \"north\": 40.6}"),
                Arguments.of("south north of north", "{\"south\": 41.0, \"west\": -3.9, \"north\": 40.6, \"east\": -3.5}"),
                Arguments.of("latitude out of range", "{\"south\": 40.2, \"west\": -3.9, \"north\": 95.0, \"east\": -3.5}"),
                Arguments.of("edge that is not a number", "{\"south\": \"a\", \"west\": -3.9, \"north\": 40.6, \"east\": -3.5}"),
                Arguments.of("malformed json", "{\"south\": "));
    }

    private static Stream<Arguments> boundsFailures() {
        return Stream.of(
                Arguments.of("map not found", new MapNotFoundException("no map"), 404),
                Arguments.of("update before the last update", new OutdatedUpdateException("outdated"), 409));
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
                Arguments.of("delete by source", delete(SOURCE_PATH)),
                Arguments.of("set bounds by id", json(put(ID_PATH + "/bounds"), BOUNDS_JSON)),
                Arguments.of("set bounds by source", json(put(SOURCE_PATH + "/bounds"), BOUNDS_JSON)),
                Arguments.of("clear bounds by id", delete(ID_PATH + "/bounds")),
                Arguments.of("clear bounds by source", delete(SOURCE_PATH + "/bounds"))
        );
    }
}
