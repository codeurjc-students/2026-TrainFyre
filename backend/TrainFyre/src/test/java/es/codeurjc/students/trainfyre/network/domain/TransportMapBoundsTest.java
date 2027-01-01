package es.codeurjc.students.trainfyre.network.domain;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Instant;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TransportMapBoundsTest {

    private static final MapMetadata METADATA = new MapMetadata(new DataSource("metro-madrid", "madrid"), "Metro de Madrid", ZoneId.of("Europe/Madrid"), null, null);
    private static final MapBounds BOUNDS = new MapBounds(new GeoPoint(40.2, -3.9), new GeoPoint(40.6, -3.5));
    private static final MapBounds OTHER_BOUNDS = new MapBounds(new GeoPoint(40.0, -4.0), new GeoPoint(41.0, -3.0));
    private static final MapId ID = new MapId(UUID.fromString("123e4567-e89b-12d3-a456-426614174000"));
    private static final Instant STORED_AT = Instant.parse("2026-12-01T10:00:00Z");
    private static final Instant NOW = Instant.parse("2026-12-04T10:00:00Z");
    private static final Line LINE = Line.createLine("L1", new LineName("L1", "Line 1"), LineType.METRO, null);
    private static final Line PERSISTED_LINE = Line.reconstitute(new LineId(1L), "L1", new LineData(new LineName("L1", "Line 1"), LineType.METRO, LineColors.defaultFor("L1")));

    private static TransportMap mapWithBounds(MapBounds bounds) {
        return TransportMap.reconstitute(ID, 2L, METADATA, bounds, STORED_AT, List.of(PERSISTED_LINE));
    }

    @Test
    void shouldHaveNoBoundsWhenTheMapIsCreatedOrReconstitutedWithoutThem() {
        assertThat(TransportMap.createTransportMap(METADATA, NOW).getMapBounds()).isNull();
        assertThat(TransportMap.createTransportMap(METADATA, List.of(LINE), NOW).getMapBounds()).isNull();
        assertThat(TransportMap.reconstitute(ID, 2L, METADATA, STORED_AT, List.of(PERSISTED_LINE)).getMapBounds()).isNull();
    }

    @Test
    void shouldCreateTheMapWithTheGivenBoundsLinesAndLastUpdate() {
        TransportMap map = TransportMap.createTransportMap(METADATA, BOUNDS, List.of(LINE), NOW);

        assertThat(map.getMapBounds()).isEqualTo(BOUNDS);
        assertThat(map.getMapMetadata()).isEqualTo(METADATA);
        assertThat(map.getLastUpdatedAt()).isEqualTo(NOW);
        assertThat(map.linesByExternalId()).containsExactly(LINE);
        assertThat(map.getVersion()).isNull();
    }

    @Test
    void shouldCreateTheMapWithoutBoundsWhenTheyAreNull() {
        assertThat(TransportMap.createTransportMap(METADATA, null, List.of(LINE), NOW).getMapBounds()).isNull();
    }

    @Test
    void shouldKeepTheGivenBoundsWhenTheMapIsReconstituted() {
        TransportMap map = mapWithBounds(BOUNDS);

        assertThat(map.getMapBounds()).isEqualTo(BOUNDS);
        assertThat(map.getId()).isEqualTo(ID);
        assertThat(map.getVersion()).isEqualTo(2L);
        assertThat(map.getLastUpdatedAt()).isEqualTo(STORED_AT);
        assertThat(map.lines()).containsExactly(PERSISTED_LINE);
    }

    @Test
    void shouldReconstituteTheMapWithoutBoundsWhenTheyAreNull() {
        assertThat(mapWithBounds(null).getMapBounds()).isNull();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidCreationArguments")
    void shouldThrowNullPointerExceptionWhenARequiredCreationArgumentIsNull(
            String scenario, MapMetadata metadata, List<Line> lines, Instant now) {
        assertThatThrownBy(() -> TransportMap.createTransportMap(metadata, BOUNDS, lines, now))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldReplaceTheBoundsAndSetTheLastUpdateWhenTheyAreUpdated() {
        TransportMap map = mapWithBounds(BOUNDS);

        map.updateBounds(OTHER_BOUNDS, NOW);

        assertThat(map.getMapBounds()).isEqualTo(OTHER_BOUNDS);
        assertThat(map.getLastUpdatedAt()).isEqualTo(NOW);
        assertThat(map.getMapMetadata()).isEqualTo(METADATA);
        assertThat(map.lines()).containsExactly(PERSISTED_LINE);
    }

    @Test
    void shouldGiveBoundsToAMapThatHadNone() {
        TransportMap map = mapWithBounds(null);

        map.updateBounds(BOUNDS, NOW);

        assertThat(map.getMapBounds()).isEqualTo(BOUNDS);
    }

    @Test
    void shouldAcceptANowEqualToTheLastUpdateWhenTheBoundsAreUpdated() {
        TransportMap map = mapWithBounds(BOUNDS);

        assertThatCode(() -> map.updateBounds(OTHER_BOUNDS, STORED_AT)).doesNotThrowAnyException();
        assertThat(map.getLastUpdatedAt()).isEqualTo(STORED_AT);
    }

    @Test
    void shouldThrowOutdatedUpdateExceptionAndKeepTheMapWhenNowIsBeforeTheLastUpdate() {
        TransportMap map = mapWithBounds(BOUNDS);

        assertThatThrownBy(() -> map.updateBounds(OTHER_BOUNDS, STORED_AT.minusSeconds(1)))
                .isInstanceOf(OutdatedUpdateException.class);

        assertThat(map.getMapBounds()).isEqualTo(BOUNDS);
        assertThat(map.getLastUpdatedAt()).isEqualTo(STORED_AT);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidUpdateArguments")
    void shouldThrowNullPointerExceptionAndKeepTheMapWhenTheBoundsUpdateHasNullArguments(
            String scenario, MapBounds bounds, Instant now) {
        TransportMap map = mapWithBounds(BOUNDS);

        assertThatThrownBy(() -> map.updateBounds(bounds, now)).isInstanceOf(NullPointerException.class);

        assertThat(map.getMapBounds()).isEqualTo(BOUNDS);
        assertThat(map.getLastUpdatedAt()).isEqualTo(STORED_AT);
    }

    private static Stream<Arguments> invalidCreationArguments() {
        return Stream.of(
                Arguments.of("metadata", null, List.of(LINE), NOW),
                Arguments.of("lines", METADATA, null, NOW),
                Arguments.of("a line", METADATA, Arrays.asList(LINE, null), NOW),
                Arguments.of("now", METADATA, List.of(LINE), null));
    }

    private static Stream<Arguments> invalidUpdateArguments() {
        return Stream.of(
                Arguments.of("bounds", null, NOW),
                Arguments.of("now", OTHER_BOUNDS, null));
    }
}
