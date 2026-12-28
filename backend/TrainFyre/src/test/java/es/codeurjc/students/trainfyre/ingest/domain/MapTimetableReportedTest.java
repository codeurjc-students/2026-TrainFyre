package es.codeurjc.students.trainfyre.ingest.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertThrows;

class MapTimetableReportedTest {

    private static final Instant NOW = Instant.parse("2026-12-28T10:00:00Z");
    private static final ZoneId ZONE = ZoneOffset.UTC;
    private static final Set<String> LINES = Set.of("C5");
    private static final Set<LocalDate> DAYS = Set.of(LocalDate.of(2026, 12, 28));

    static Stream<Executable> missingValues() {
        return Stream.of(
                () -> new MapTimetableReported(null, "10", LINES, ZONE, NOW, DAYS),
                () -> new MapTimetableReported("renfe", null, LINES, ZONE, NOW, DAYS),
                () -> new MapTimetableReported("renfe", "10", null, ZONE, NOW, DAYS),
                () -> new MapTimetableReported("renfe", "10", LINES, null, NOW, DAYS),
                () -> new MapTimetableReported("renfe", "10", LINES, ZONE, null, DAYS),
                () -> new MapTimetableReported("renfe", "10", LINES, ZONE, NOW, null));
    }

    @ParameterizedTest(name = "missing value {index}")
    @MethodSource("missingValues")
    void shouldRejectMissingValues(Executable creation) {
        assertThrows(NullPointerException.class, creation);
    }

    @Test
    void shouldRejectAMapWithoutLinesBecauseItWouldWithdrawAllOfThem() {
        Set<String> noLines = Set.of();

        assertThrows(IllegalArgumentException.class, () -> new MapTimetableReported("renfe", "10", noLines, ZONE, NOW, DAYS));
    }
}
