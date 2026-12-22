package es.codeurjc.students.trainfyre.users.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AlertMapTest {

    private static final UUID MAP_ID = UUID.fromString("00000000-0000-4000-8000-000000000001");
    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");
    private static final AlertLine C1 = new AlertLine(1L, "C1", "C1");
    private static final AlertLine C2 = new AlertLine(2L, "C2", "C2");
    private static final AlertMap MAP = new AlertMap(MAP_ID, "renfe", "madrid", "Cercanías Madrid", MADRID,
            List.of(C1, C2));

    @ParameterizedTest(name = "{0}")
    @MethodSource("nullValues")
    void shouldRejectNullValues(String scenario, Executable creation) {
        assertThatThrownBy(creation::execute).isInstanceOf(NullPointerException.class);
    }

    private static Stream<Arguments> nullValues() {
        return Stream.of(
                Arguments.of("map id", (Executable) () -> new AlertMap(null, "renfe", "madrid", "Madrid", MADRID, List.of())),
                Arguments.of("provider", (Executable) () -> new AlertMap(MAP_ID, null, "madrid", "Madrid", MADRID, List.of())),
                Arguments.of("external id", (Executable) () -> new AlertMap(MAP_ID, "renfe", null, "Madrid", MADRID, List.of())),
                Arguments.of("name", (Executable) () -> new AlertMap(MAP_ID, "renfe", "madrid", null, MADRID, List.of())),
                Arguments.of("timezone", (Executable) () -> new AlertMap(MAP_ID, "renfe", "madrid", "Madrid", null, List.of())),
                Arguments.of("lines", (Executable) () -> new AlertMap(MAP_ID, "renfe", "madrid", "Madrid", MADRID, null)),
                Arguments.of("a line", (Executable) () -> new AlertMap(MAP_ID, "renfe", "madrid", "Madrid", MADRID,
                        Arrays.asList(C1, null))),
                Arguments.of("line id", (Executable) () -> new AlertLine(null, "C1", "C1")),
                Arguments.of("line external id", (Executable) () -> new AlertLine(1L, null, "C1")),
                Arguments.of("line code", (Executable) () -> new AlertLine(1L, "C1", null))
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidValues")
    void shouldRejectBlankTextsAndRepeatedLines(String scenario, Executable creation) {
        assertThatThrownBy(creation::execute).isInstanceOf(IllegalArgumentException.class);
    }

    private static Stream<Arguments> invalidValues() {
        return Stream.of(
                Arguments.of("blank provider", (Executable) () -> new AlertMap(MAP_ID, " ", "madrid", "Madrid", MADRID, List.of())),
                Arguments.of("blank external id", (Executable) () -> new AlertMap(MAP_ID, "renfe", " ", "Madrid", MADRID, List.of())),
                Arguments.of("blank name", (Executable) () -> new AlertMap(MAP_ID, "renfe", "madrid", " ", MADRID, List.of())),
                Arguments.of("repeated line id", (Executable) () -> new AlertMap(MAP_ID, "renfe", "madrid", "Madrid", MADRID,
                        List.of(C1, new AlertLine(1L, "C9", "C9")))),
                Arguments.of("repeated external id", (Executable) () -> new AlertMap(MAP_ID, "renfe", "madrid", "Madrid", MADRID,
                        List.of(C1, new AlertLine(9L, "C1", "C9")))),
                Arguments.of("blank line external id", (Executable) () -> new AlertLine(1L, " ", "C1")),
                Arguments.of("blank line code", (Executable) () -> new AlertLine(1L, "C1", " "))
        );
    }

    @Test
    void shouldFindTheLinesWithTheGivenExternalIdsInThatOrderLeavingOutTheUnknownOnes() {
        assertThat(MAP.linesWithExternalIds(List.of("C2", "C7", "C1"))).containsExactly(C2, C1);
        assertThat(MAP.linesWithExternalIds(List.of("C7"))).isEmpty();
    }

    @Test
    void shouldKeepItsOwnCopyOfTheLines() {
        List<AlertLine> lines = new ArrayList<>(List.of(C1));
        AlertMap map = new AlertMap(MAP_ID, "renfe", "madrid", "Madrid", MADRID, lines);

        lines.add(C2);

        assertThat(map.lines()).containsExactly(C1);
    }
}
