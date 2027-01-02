package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web;

import es.codeurjc.students.trainfyre.network.application.port.in.GetMapStopsUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.GetMapStopsUseCase.MapStops;
import es.codeurjc.students.trainfyre.network.application.port.in.query.GetMapStopsQuery;
import es.codeurjc.students.trainfyre.network.application.port.in.ref.MapRef;
import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.network.domain.GeoPoint;
import es.codeurjc.students.trainfyre.network.domain.Line;
import es.codeurjc.students.trainfyre.network.domain.LineData;
import es.codeurjc.students.trainfyre.network.domain.LineColors;
import es.codeurjc.students.trainfyre.network.domain.LineId;
import es.codeurjc.students.trainfyre.network.domain.LineName;
import es.codeurjc.students.trainfyre.network.domain.LineStops;
import es.codeurjc.students.trainfyre.network.domain.LineType;
import es.codeurjc.students.trainfyre.network.domain.MapNotFoundException;
import es.codeurjc.students.trainfyre.network.domain.Stop;
import es.codeurjc.students.trainfyre.network.domain.StopSequence;
import es.codeurjc.students.trainfyre.security.infrastructure.adapter.in.jwt.AuthenticatedUserJwtConverter;
import es.codeurjc.students.trainfyre.security.infrastructure.adapter.out.jwt.NimbusAccessTokenIssuer;
import es.codeurjc.students.trainfyre.security.infrastructure.config.JwtConfiguration;
import es.codeurjc.students.trainfyre.security.infrastructure.config.SecurityConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MapStopsController.class)
@Import({
        NetworkExceptionHandler.class,
        SecurityConfiguration.class,
        JwtConfiguration.class,
        NimbusAccessTokenIssuer.class,
        AuthenticatedUserJwtConverter.class
})
class MapStopsControllerIntegrationTest {

    private static final UUID MAP_ID = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
    private static final String BY_ID = "/api/v2/maps/" + MAP_ID + "/stops";
    private static final String BY_SOURCE = "/api/v2/maps/sources/metro-madrid/madrid/stops";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GetMapStopsUseCase getMapStopsUseCase;

    private static Line line(long id, String externalId, LineStops stops) {
        return Line.reconstitute(new LineId(id), externalId, new LineData(new LineName(externalId, null), LineType.METRO, LineColors.defaultFor(externalId), null, stops));
    }

    static Stream<Arguments> paths() {
        return Stream.of(
                Arguments.of("by id", BY_ID, new MapRef.ById(MAP_ID)),
                Arguments.of("by source", BY_SOURCE, new MapRef.BySource(new DataSource("metro-madrid", "madrid"))));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("paths")
    void shouldAnswerTheStopsAndWhereEachLineStopsInOrderWhenAnonymousGetsThem(String scenario, String path, MapRef ref) throws Exception {
        LineStops stops = new LineStops(
                List.of(new StopSequence("Sol", List.of("par_10", "par_9")), new StopSequence(null, List.of("par_9", "par_10"))),
                List.of("par_10", "par_9"));
        when(getMapStopsUseCase.execute(new GetMapStopsQuery(ref))).thenReturn(new MapStops(
                List.of(line(6L, "L10", stops), line(5L, "L2", null)),
                List.of(new Stop("par_10", "est_1", "Atocha", new GeoPoint(40.4065, -3.6895)), new Stop("par_9", null, "Sol", new GeoPoint(40.4168, -3.7032)))));

        mockMvc.perform(get(path)).andExpect(status().isOk()).andExpect(content().json("""
                {
                  "stops": [
                    {"externalId": "par_9", "stationExternalId": null, "name": "Sol", "latitude": 40.4168, "longitude": -3.7032},
                    {"externalId": "par_10", "stationExternalId": "est_1", "name": "Atocha", "latitude": 40.4065, "longitude": -3.6895}
                  ],
                  "lines": [
                    {"lineId": 5, "externalId": "L2", "stopSequences": [], "stopExternalIds": []},
                    {"lineId": 6, "externalId": "L10",
                     "stopSequences": [
                       {"headsign": "Sol", "stopExternalIds": ["par_10", "par_9"]},
                       {"headsign": null, "stopExternalIds": ["par_9", "par_10"]}
                     ],
                     "stopExternalIds": ["par_10", "par_9"]}
                  ]
                }""", JsonCompareMode.STRICT));
    }

    @ParameterizedTest
    @ValueSource(strings = {"application/yaml", "application/hal+json"})
    void shouldAnswerOnlyInJson(String format) throws Exception {
        when(getMapStopsUseCase.execute(any())).thenReturn(new MapStops(List.of(), List.of()));

        mockMvc.perform(get(BY_ID).header(HttpHeaders.ACCEPT, format)).andExpect(status().isNotAcceptable());
    }

    @Test
    void shouldAnswerNotFoundWhenTheMapDoesNotExist() throws Exception {
        when(getMapStopsUseCase.execute(any())).thenThrow(new MapNotFoundException("no map"));

        mockMvc.perform(get(BY_ID)).andExpect(status().isNotFound());
    }
}
