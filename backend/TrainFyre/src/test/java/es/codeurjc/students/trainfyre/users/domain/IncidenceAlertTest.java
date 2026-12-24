package es.codeurjc.students.trainfyre.users.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class IncidenceAlertTest {

    private static final UUID ID = UUID.randomUUID();
    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");
    private static final AlertedLines LINES = new AlertedLines("Cercanías Madrid", MADRID, List.of("C1"));
    private static final Instant START = Instant.parse("2026-12-21T07:00:00Z");
    private static final IncidenceSummary SUMMARY = new IncidenceSummary("Avería", "Tren averiado", "LOW", "OTHER");

    @ParameterizedTest(name = "{0}")
    @MethodSource("nullValues")
    void shouldRejectNullValues(String value, Executable creation) {
        assertThatThrownBy(creation::execute).isInstanceOf(NullPointerException.class);
    }

    private static Stream<Arguments> nullValues() {
        return Stream.of(
                Arguments.of("incidence id", (Executable) () -> new IncidenceAlert(null, 0L, LINES, START, START, false, SUMMARY)),
                Arguments.of("lines", (Executable) () -> new IncidenceAlert(ID, 0L, null, START, START, false, SUMMARY)),
                Arguments.of("start", (Executable) () -> new IncidenceAlert(ID, 0L, LINES, null, START, false, SUMMARY)),
                Arguments.of("end", (Executable) () -> new IncidenceAlert(ID, 0L, LINES, START, null, false, SUMMARY)),
                Arguments.of("summary", (Executable) () -> new IncidenceAlert(ID, 0L, LINES, START, START, false, null)),
                Arguments.of("map name", (Executable) () -> new AlertedLines(null, MADRID, List.of("C1"))),
                Arguments.of("timezone", (Executable) () -> new AlertedLines("Madrid", null, List.of("C1"))),
                Arguments.of("codes", (Executable) () -> new AlertedLines("Madrid", MADRID, null)),
                Arguments.of("name", (Executable) () -> new IncidenceSummary(null, "s", "LOW", "OTHER")),
                Arguments.of("summary text", (Executable) () -> new IncidenceSummary("n", null, "LOW", "OTHER")),
                Arguments.of("severity", (Executable) () -> new IncidenceSummary("n", "s", null, "OTHER")),
                Arguments.of("cause", (Executable) () -> new IncidenceSummary("n", "s", "LOW", null))
        );
    }

    @Test
    void shouldRejectANegativeVersionAnEndBeforeTheStartAndNoLines() {
        assertThatThrownBy(() -> new IncidenceAlert(ID, -1L, LINES, START, START, false, SUMMARY))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new IncidenceAlert(ID, 0L, LINES, START, START.minusSeconds(1), false, SUMMARY))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new AlertedLines("Madrid", MADRID, List.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldBeNewOnlyForTheFirstVersion() {
        assertThat(new IncidenceAlert(ID, 0L, LINES, START, START, false, SUMMARY).isNew()).isTrue();
        assertThat(new IncidenceAlert(ID, 1L, LINES, START, START, false, SUMMARY).isNew()).isFalse();
    }

    @Test
    void shouldKeepItsOwnCopyOfTheCodes() {
        List<String> codes = new ArrayList<>(List.of("C1"));
        AlertedLines lines = new AlertedLines("Madrid", MADRID, codes);

        codes.add("C2");

        assertThat(lines.codes()).containsExactly("C1");
    }
}
