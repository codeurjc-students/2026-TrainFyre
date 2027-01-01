package es.codeurjc.students.trainfyre.statistics.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TrackedMapTest {

    private static final UUID MAP_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final ZoneId ZONE = ZoneId.of("Europe/Madrid");
    private static final TrackedLine FIRST = new TrackedLine(1L, "C1", "C1");
    private static final TrackedLine SECOND = new TrackedLine(2L, "C2", "Ramal");

    @ParameterizedTest(name = "{0}")
    @MethodSource("nullArguments")
    void shouldThrowNullPointerExceptionWhenAnArgumentIsNull(String name, Executable creation) {
        assertThatThrownBy(creation::execute).isInstanceOf(NullPointerException.class);
    }

    static Stream<Arguments> nullArguments() {
        return Stream.of(
                Arguments.of("null map id", (Executable) () -> TrackedMap.of(null, "renfe", "madrid", ZONE, List.of())),
                Arguments.of("null provider", (Executable) () -> TrackedMap.of(MAP_ID, null, "madrid", ZONE, List.of())),
                Arguments.of("null external id", (Executable) () -> TrackedMap.of(MAP_ID, "renfe", null, ZONE, List.of())),
                Arguments.of("null timezone", (Executable) () -> TrackedMap.of(MAP_ID, "renfe", "madrid", null, List.of())),
                Arguments.of("null lines", (Executable) () -> TrackedMap.of(MAP_ID, "renfe", "madrid", ZONE, null)),
                Arguments.of("null line", (Executable) () -> TrackedMap.of(MAP_ID, "renfe", "madrid", ZONE, Arrays.asList(FIRST, null))));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " "})
    void shouldThrowIllegalArgumentExceptionWhenTheProviderOrTheExternalIdIsBlank(String blank) {
        assertThatThrownBy(() -> TrackedMap.of(MAP_ID, blank, "madrid", ZONE, List.of())).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> TrackedMap.of(MAP_ID, "renfe", blank, ZONE, List.of())).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldThrowIllegalArgumentExceptionWhenTwoLinesShareTheLineIdOrTheExternalId() {
        assertThatThrownBy(() -> TrackedMap.of(MAP_ID, "renfe", "madrid", ZONE, List.of(FIRST, new TrackedLine(1L, "C9", "C9"))))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> TrackedMap.of(MAP_ID, "renfe", "madrid", ZONE, List.of(FIRST, new TrackedLine(9L, "C1", "C1"))))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldBeActiveAndKeepEveryValue() {
        TrackedMap map = TrackedMap.of(MAP_ID, "renfe", "madrid", ZONE, List.of(FIRST, SECOND));

        assertThat(map.mapId()).isEqualTo(MAP_ID);
        assertThat(map.provider()).isEqualTo("renfe");
        assertThat(map.externalId()).isEqualTo("madrid");
        assertThat(map.timezone()).isEqualTo(ZONE);
        assertThat(map.lines()).containsExactly(FIRST, SECOND);
        assertThat(map.active()).isTrue();
    }

    @Test
    void shouldKeepItsOwnUnmodifiableCopyOfTheLines() {
        List<TrackedLine> lines = new ArrayList<>(List.of(FIRST));
        TrackedMap map = TrackedMap.of(MAP_ID, "renfe", "madrid", ZONE, lines);

        lines.add(SECOND);

        assertThat(map.lines()).containsExactly(FIRST);
        assertThatThrownBy(() -> map.lines().add(SECOND)).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void shouldRejectAnInactiveMapThatStillHasLines() {
        assertThatThrownBy(() -> new TrackedMap(MAP_ID, "renfe", "madrid", ZONE, List.of(FIRST), false))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldHaveStatisticsOfTheWholeMapAndOfEachOfItsLines() {
        TrackedMap map = TrackedMap.of(MAP_ID, "renfe", "madrid", ZONE, List.of(FIRST, SECOND));

        assertThat(map.targets()).containsExactly(new MapTarget(MAP_ID), new LineTarget(MAP_ID, 1L), new LineTarget(MAP_ID, 2L));
    }

    @Test
    void shouldFindTheLineIdOfALineByItsExternalId() {
        TrackedMap map = TrackedMap.of(MAP_ID, "renfe", "madrid", ZONE, List.of(FIRST, SECOND));

        assertThat(map.lineIdOf("C2")).contains(2L);
    }

    @Test
    void shouldFindNoLineIdWhenTheMapHasNoLineWithThatExternalId() {
        TrackedMap map = TrackedMap.of(MAP_ID, "renfe", "madrid", ZONE, List.of(FIRST));

        assertThat(map.lineIdOf("C9")).isEmpty();
    }

    @Test
    void shouldNameTheLinesWithTheirCodesInTheOrderOfTheMap() {
        TrackedMap map = TrackedMap.of(MAP_ID, "renfe", "madrid", ZONE, List.of(FIRST, SECOND));

        assertThat(map.codesOf(List.of("C2", "C1"))).containsExactly(FIRST.code(), "Ramal");
    }

    @Test
    void shouldNameTheLinesItDoesNotHaveWithTheirExternalIdAfterTheRest() {
        TrackedMap map = TrackedMap.of(MAP_ID, "renfe", "madrid", ZONE, List.of(FIRST, SECOND));

        assertThat(map.codesOf(List.of("C9", "C2", "C8"))).containsExactly("Ramal", "C9", "C8");
    }

    @Test
    void shouldThrowNullPointerExceptionWhenLookingForANullExternalId() {
        TrackedMap map = TrackedMap.of(MAP_ID, "renfe", "madrid", ZONE, List.of(FIRST));

        assertThatThrownBy(() -> map.lineIdOf(null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> map.codesOf(null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldBecomeInactiveWithoutLinesWhenRemovedAndKeepTheRest() {
        TrackedMap removed = TrackedMap.of(MAP_ID, "renfe", "madrid", ZONE, List.of(FIRST, SECOND)).removed();

        assertThat(removed.active()).isFalse();
        assertThat(removed.lines()).isEmpty();
        assertThat(removed.mapId()).isEqualTo(MAP_ID);
        assertThat(removed.provider()).isEqualTo("renfe");
        assertThat(removed.externalId()).isEqualTo("madrid");
        assertThat(removed.timezone()).isEqualTo(ZONE);
    }

    @Test
    void shouldFindTheExternalIdOfALineByItsId() {
        TrackedMap map = TrackedMap.of(UUID.randomUUID(), "renfe", "10", ZoneId.of("Europe/Madrid"), List.of(new TrackedLine(7L, "C5", "C-5")));

        assertThat(map.externalIdOf(7L)).contains("C5");
        assertThat(map.externalIdOf(8L)).isEmpty();
    }
}
