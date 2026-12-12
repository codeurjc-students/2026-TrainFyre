package es.codeurjc.students.trainfyre.network.application.service;

import es.codeurjc.students.trainfyre.network.application.port.in.UpdateMapBoundsUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.command.UpdateMapBoundsCommand;
import es.codeurjc.students.trainfyre.network.application.port.in.ref.MapRef;
import es.codeurjc.students.trainfyre.network.application.port.out.TransportMapPort;
import es.codeurjc.students.trainfyre.network.domain.GeoPoint;
import es.codeurjc.students.trainfyre.network.domain.MapBounds;
import es.codeurjc.students.trainfyre.network.domain.MapId;
import es.codeurjc.students.trainfyre.network.domain.MapMetadata;
import es.codeurjc.students.trainfyre.network.domain.MapNotFoundException;
import es.codeurjc.students.trainfyre.network.domain.OutdatedUpdateException;
import es.codeurjc.students.trainfyre.network.domain.TransportMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

import static es.codeurjc.students.trainfyre.network.application.service.MapRefFixtures.SOURCE;
import static es.codeurjc.students.trainfyre.network.application.service.MapRefFixtures.givenLookupFails;
import static es.codeurjc.students.trainfyre.network.application.service.MapRefFixtures.givenMapFound;
import static es.codeurjc.students.trainfyre.network.application.service.MapRefFixtures.givenNoMapFound;
import static es.codeurjc.students.trainfyre.network.application.service.MapRefFixtures.verifyLookedUp;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class UpdateMapBoundsServiceTest {

    private static final String MAP_REFS = "es.codeurjc.students.trainfyre.network.application.service.MapRefFixtures#mapRefs";
    private static final MapMetadata METADATA = new MapMetadata(SOURCE, "Cercanias Madrid", ZoneId.of("Europe/Madrid"), null, null);
    private static final MapBounds OLD_BOUNDS = new MapBounds(new GeoPoint(40.0, -4.0), new GeoPoint(41.0, -3.0));
    private static final MapBounds NEW_BOUNDS = new MapBounds(new GeoPoint(40.2, -3.9), new GeoPoint(40.6, -3.5));
    private static final Instant CREATED_AT = Instant.parse("2025-12-31T10:00:00Z");
    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");

    @Mock
    private TransportMapPort transportMapPort;
    private UpdateMapBoundsUseCase updateMapBoundsUseCase;
    private TransportMap existingMap;

    @BeforeEach
    void setUp() {
        updateMapBoundsUseCase = new UpdateMapBoundsService(
                transportMapPort, new MapResolver(transportMapPort, new MapSourcePolicy(transportMapPort)));
        existingMap = TransportMap.reconstitute(MapId.generate(), 0L, METADATA, OLD_BOUNDS, CREATED_AT, List.of());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource(MAP_REFS)
    void shouldReplaceTheBoundsOfTheMapFoundByTheRefAndSaveItWhenCommandIsValid(String scenario, MapRef mapRef) {
        givenMapFound(transportMapPort, mapRef, existingMap);

        Void result = updateMapBoundsUseCase.execute(new UpdateMapBoundsCommand(mapRef, NEW_BOUNDS, NOW));

        TransportMap saved = captureSavedMap();
        assertThat(result).isNull();
        assertThat(saved).isSameAs(existingMap);
        assertThat(saved.getMapBounds()).isEqualTo(NEW_BOUNDS);
        assertThat(saved.getLastUpdatedAt()).isEqualTo(NOW);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource(MAP_REFS)
    void shouldThrowMapNotFoundExceptionWithoutSavingWhenNoMapMatchesTheRef(String scenario, MapRef mapRef) {
        givenNoMapFound(transportMapPort, mapRef);

        assertThatThrownBy(() -> updateMapBoundsUseCase.execute(new UpdateMapBoundsCommand(mapRef, NEW_BOUNDS, NOW)))
                .isInstanceOf(MapNotFoundException.class);
        verify(transportMapPort, never()).save(any(TransportMap.class));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource(MAP_REFS)
    void shouldPropagateExceptionWithoutSavingWhenTheMapLookupFails(String scenario, MapRef mapRef) {
        RuntimeException lookupFailure = new RuntimeException("Could not look up transport map");
        givenLookupFails(transportMapPort, mapRef, lookupFailure);

        assertThatThrownBy(() -> updateMapBoundsUseCase.execute(new UpdateMapBoundsCommand(mapRef, NEW_BOUNDS, NOW)))
                .isSameAs(lookupFailure);
        verify(transportMapPort, never()).save(any(TransportMap.class));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource(MAP_REFS)
    void shouldThrowOutdatedUpdateExceptionWithoutSavingWhenNowIsBeforeTheLastUpdate(String scenario, MapRef mapRef) {
        givenMapFound(transportMapPort, mapRef, existingMap);

        assertThatThrownBy(() -> updateMapBoundsUseCase.execute(new UpdateMapBoundsCommand(mapRef, NEW_BOUNDS, CREATED_AT.minusSeconds(1))))
                .isInstanceOf(OutdatedUpdateException.class);
        verify(transportMapPort, never()).save(any(TransportMap.class));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource(MAP_REFS)
    void shouldPropagateExceptionWhenSavingFails(String scenario, MapRef mapRef) {
        givenMapFound(transportMapPort, mapRef, existingMap);
        RuntimeException persistenceFailure = new RuntimeException("Could not save transport map");
        doThrow(persistenceFailure).when(transportMapPort).save(any(TransportMap.class));

        assertThatThrownBy(() -> updateMapBoundsUseCase.execute(new UpdateMapBoundsCommand(mapRef, NEW_BOUNDS, NOW)))
                .isSameAs(persistenceFailure);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource(MAP_REFS)
    void shouldFindTheMapBeforeSavingIt(String scenario, MapRef mapRef) {
        givenMapFound(transportMapPort, mapRef, existingMap);

        updateMapBoundsUseCase.execute(new UpdateMapBoundsCommand(mapRef, NEW_BOUNDS, NOW));

        InOrder inOrder = inOrder(transportMapPort);
        verifyLookedUp(inOrder, transportMapPort, mapRef);
        inOrder.verify(transportMapPort).save(any(TransportMap.class));
    }

    private TransportMap captureSavedMap() {
        ArgumentCaptor<TransportMap> captor = ArgumentCaptor.forClass(TransportMap.class);
        verify(transportMapPort).save(captor.capture());
        return captor.getValue();
    }
}
