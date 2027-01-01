package es.codeurjc.students.trainfyre.statistics.domain.event;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.common.domain.Occurrence;
import es.codeurjc.students.trainfyre.statistics.domain.AffectedNetwork;
import es.codeurjc.students.trainfyre.statistics.domain.Cause;
import es.codeurjc.students.trainfyre.statistics.domain.Classification;
import es.codeurjc.students.trainfyre.statistics.domain.Description;
import es.codeurjc.students.trainfyre.statistics.domain.Incidence;
import es.codeurjc.students.trainfyre.statistics.domain.Severity;
import es.codeurjc.students.trainfyre.statistics.domain.event.IncidenceChanged.Details;
import es.codeurjc.students.trainfyre.statistics.domain.event.IncidenceChanged.Lines;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Duration;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.statistics.IncidenceTestBuilder.anIncidence;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class IncidenceChangedTest {

    private static final UUID ID = UUID.fromString("00000000-0000-4000-8000-000000000001");
    private static final Lines LINES = new Lines("renfe", "map-1", List.of("C1", "C2"));
    private static final Instant START = Instant.parse("2026-12-21T07:00:00Z");
    private static final Instant END = START.plus(Duration.ofMinutes(30));
    private static final Details DETAILS = new Details("Avería", "Tren averiado en Atocha", "MODERATE", "TECHNICAL_PROBLEM");

    @Test
    void shouldDescribeAnIncidenceWithItsRevision() {
        Incidence incidence = anIncidence()
                .withAffectedNetwork(new AffectedNetwork(new DataSource("renfe", "map-1"), List.of("C1", "C2")))
                .withOccurrence(new Occurrence(ZonedDateTime.parse("2026-12-21T08:00:00+01:00[Europe/Madrid]"),
                        Duration.ofMinutes(30)))
                .withDescription(new Description("Avería", "Tren averiado en Atocha"))
                .withClassification(new Classification(Severity.MODERATE, Cause.TECHNICAL_PROBLEM))
                .withVersion(8L)
                .withRevision(3L)
                .build();

        IncidenceChanged event = IncidenceChanged.of(incidence);

        assertThat(event).isEqualTo(new IncidenceChanged(incidence.getId(), 3L, LINES, START, END, false, DETAILS));
    }

    @Test
    void shouldSayThatTheEndIsNotKnownWhenTheIncidenceIsOpenEnded() {
        Incidence incidence = anIncidence()
                .withOccurrence(new Occurrence(ZonedDateTime.parse("2026-12-21T07:00:00Z"), Duration.ofMinutes(30), true))
                .build();

        IncidenceChanged event = IncidenceChanged.of(incidence);

        assertThat(event.openEnded()).isTrue();
        assertThat(event.end()).isEqualTo(END);
    }

    @Test
    void shouldEndWhenItStartsForAnInstantaneousIncidence() {
        Incidence incidence = anIncidence()
                .withOccurrence(new Occurrence(ZonedDateTime.parse("2026-12-21T07:00:00Z"), Duration.ZERO))
                .withClassification(new Classification(Severity.INFORMATIONAL, Cause.OTHER))
                .build();

        IncidenceChanged event = IncidenceChanged.of(incidence);

        assertThat(event.end()).isEqualTo(event.start()).isEqualTo(START);
    }

    @Test
    void shouldRejectANullIncidence() {
        assertThatThrownBy(() -> IncidenceChanged.of(null)).isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest(name = "{0} null")
    @MethodSource("nullValues")
    void shouldRejectNullValues(String value, UUID id, Lines lines, Instant start, Instant end, Details details) {
        assertThatThrownBy(() -> new IncidenceChanged(id, 0L, lines, start, end, false, details))
                .isInstanceOf(NullPointerException.class);
    }

    private static Stream<Arguments> nullValues() {
        return Stream.of(
                Arguments.of("incidenceId", null, LINES, START, END, DETAILS),
                Arguments.of("lines", ID, null, START, END, DETAILS),
                Arguments.of("start", ID, LINES, null, END, DETAILS),
                Arguments.of("end", ID, LINES, START, null, DETAILS),
                Arguments.of("details", ID, LINES, START, END, null)
        );
    }

    @Test
    void shouldRejectANegativeRevisionOrAnEndBeforeTheStart() {
        assertThatThrownBy(() -> new IncidenceChanged(ID, -1L, LINES, START, END, false, DETAILS))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new IncidenceChanged(ID, 0L, LINES, END, START, false, DETAILS))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectNullPartsOfTheLinesAndTheDetails() {
        List<String> lineIds = List.of("C1");

        assertThatThrownBy(() -> new Lines(null, "map-1", lineIds)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new Lines("renfe", null, lineIds)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new Lines("renfe", "map-1", null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new Details(null, "s", "LOW", "OTHER")).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new Details("n", null, "LOW", "OTHER")).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new Details("n", "s", null, "OTHER")).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new Details("n", "s", "LOW", null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldKeepItsOwnCopyOfTheLines() {
        List<String> lineIds = new ArrayList<>(List.of("C1"));
        Lines lines = new Lines("renfe", "map-1", lineIds);

        lineIds.add("C2");

        assertThat(lines.lineExternalIds()).containsExactly("C1");
        assertThatThrownBy(() -> lines.lineExternalIds().add("C3")).isInstanceOf(UnsupportedOperationException.class);
    }
}
