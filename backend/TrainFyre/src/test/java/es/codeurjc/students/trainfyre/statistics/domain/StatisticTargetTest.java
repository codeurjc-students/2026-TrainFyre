package es.codeurjc.students.trainfyre.statistics.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StatisticTargetTest {

    private static final UUID MAP_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID OTHER_MAP_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final Long LINE_ID = 7L;
    private static final Long OTHER_LINE_ID = 8L;

    @ParameterizedTest(name = "{0}")
    @MethodSource("nullArguments")
    void shouldThrowNullPointerExceptionWhenAnArgumentIsNull(String name, Runnable creation) {
        assertThatThrownBy(creation::run).isInstanceOf(NullPointerException.class);
    }

    static Stream<Arguments> nullArguments() {
        return Stream.of(
                Arguments.of("MapTarget with null mapId", (Runnable) () -> new MapTarget(null)),
                Arguments.of("LineTarget with null mapId", (Runnable) () -> new LineTarget(null, LINE_ID)),
                Arguments.of("LineTarget with null lineId", (Runnable) () -> new LineTarget(MAP_ID, null)));
    }

    @Test
    void shouldKeepTheIdsWhenTheTargetsAreValid() {
        MapTarget mapTarget = new MapTarget(MAP_ID);
        LineTarget lineTarget = new LineTarget(MAP_ID, LINE_ID);

        assertThat(mapTarget.mapId()).isEqualTo(MAP_ID);
        assertThat(lineTarget.mapId()).isEqualTo(MAP_ID);
        assertThat(lineTarget.lineId()).isEqualTo(LINE_ID);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("equalTargets")
    void shouldBeEqualWhenTheyTargetTheSameMapOrLine(String name, StatisticTarget first, StatisticTarget second) {
        assertThat(first).isEqualTo(second).hasSameHashCodeAs(second);
    }

    static Stream<Arguments> equalTargets() {
        return Stream.of(
                Arguments.of("same map", new MapTarget(MAP_ID), new MapTarget(MAP_ID)),
                Arguments.of("same line of the same map", new LineTarget(MAP_ID, LINE_ID), new LineTarget(MAP_ID, LINE_ID)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("differentTargets")
    void shouldNotBeEqualWhenTheyTargetDifferentMapsOrLines(String name, StatisticTarget first, StatisticTarget second) {
        assertThat(first).isNotEqualTo(second);
    }

    static Stream<Arguments> differentTargets() {
        return Stream.of(
                Arguments.of("different maps", new MapTarget(MAP_ID), new MapTarget(OTHER_MAP_ID)),
                Arguments.of("same line id in different maps", new LineTarget(MAP_ID, LINE_ID), new LineTarget(OTHER_MAP_ID, LINE_ID)),
                Arguments.of("different lines of the same map", new LineTarget(MAP_ID, LINE_ID), new LineTarget(MAP_ID, OTHER_LINE_ID)),
                Arguments.of("a map and one of its lines", new MapTarget(MAP_ID), new LineTarget(MAP_ID, LINE_ID)));
    }
}
