package es.codeurjc.students.trainfyre.network.application.service;

import es.codeurjc.students.trainfyre.network.application.port.in.GetMapStopsUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.GetMapStopsUseCase.MapStops;
import es.codeurjc.students.trainfyre.network.application.port.in.query.GetMapStopsQuery;
import es.codeurjc.students.trainfyre.network.application.port.in.ref.MapRef;
import es.codeurjc.students.trainfyre.network.application.port.out.StopPort;
import es.codeurjc.students.trainfyre.network.application.port.out.TransportMapPort;
import es.codeurjc.students.trainfyre.network.domain.GeoPoint;
import es.codeurjc.students.trainfyre.network.domain.Line;
import es.codeurjc.students.trainfyre.network.domain.LineData;
import es.codeurjc.students.trainfyre.network.domain.LineColors;
import es.codeurjc.students.trainfyre.network.domain.LineId;
import es.codeurjc.students.trainfyre.network.domain.LineName;
import es.codeurjc.students.trainfyre.network.domain.LineType;
import es.codeurjc.students.trainfyre.network.domain.MapId;
import es.codeurjc.students.trainfyre.network.domain.MapMetadata;
import es.codeurjc.students.trainfyre.network.domain.MapNotFoundException;
import es.codeurjc.students.trainfyre.network.domain.Stop;
import es.codeurjc.students.trainfyre.network.domain.TransportMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

import static es.codeurjc.students.trainfyre.network.application.service.MapRefFixtures.BY_SOURCE;
import static es.codeurjc.students.trainfyre.network.application.service.MapRefFixtures.SOURCE;
import static es.codeurjc.students.trainfyre.network.application.service.MapRefFixtures.givenMapFound;
import static es.codeurjc.students.trainfyre.network.application.service.MapRefFixtures.givenNoMapFound;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetMapStopsServiceTest {

    private static final Stop ATOCHA = new Stop("18000", null, "Madrid-Atocha Cercanías", new GeoPoint(40.4065, -3.6895));
    private static final Line LINE = Line.reconstitute(new LineId(7L), "C5", new LineData(new LineName("C5", null), LineType.RAIL, LineColors.defaultFor("C5")));
    private static final TransportMap MAP = TransportMap.reconstitute(MapId.generate(), 0L,
            new MapMetadata(SOURCE, "Cercanias Madrid", ZoneId.of("Europe/Madrid"), null, null),
            Instant.parse("2026-12-30T10:00:00Z"), List.of(LINE));

    @Mock
    private TransportMapPort transportMapPort;
    @Mock
    private StopPort stopPort;
    private GetMapStopsUseCase getMapStopsUseCase;

    @BeforeEach
    void setUp() {
        getMapStopsUseCase = new GetMapStopsService(new MapResolver(transportMapPort, new MapSourcePolicy(transportMapPort)), stopPort);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("es.codeurjc.students.trainfyre.network.application.service.MapRefFixtures#mapRefs")
    void shouldReturnTheLinesAndTheStopsOfTheMapFoundByTheRef(String scenario, MapRef mapRef) {
        givenMapFound(transportMapPort, mapRef, MAP);
        when(stopPort.findAllOf(MAP.getId())).thenReturn(List.of(ATOCHA));

        MapStops result = getMapStopsUseCase.execute(new GetMapStopsQuery(mapRef));

        assertThat(result.lines()).containsExactly(LINE);
        assertThat(result.stops()).containsExactly(ATOCHA);
    }

    @Test
    void shouldThrowMapNotFoundExceptionWhenNoMapMatchesTheRef() {
        givenNoMapFound(transportMapPort, BY_SOURCE);
        GetMapStopsQuery query = new GetMapStopsQuery(BY_SOURCE);

        assertThatThrownBy(() -> getMapStopsUseCase.execute(query)).isInstanceOf(MapNotFoundException.class);
    }

    @Test
    void shouldRejectAQueryWithoutMap() {
        assertThatThrownBy(() -> new GetMapStopsQuery(null)).isInstanceOf(NullPointerException.class);
    }
}
