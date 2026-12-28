package es.codeurjc.students.trainfyre.statistics.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SourceCoverageTest {

    private static final SourceCoverageId RENFE_ON_MONDAY =
            new SourceCoverageId("renfe", SourceKind.INCIDENCES, LocalDate.of(2026, 12, 28));

    @Test
    void shouldNoteEachHourInWhichTheSourceAnsweredOnlyOnce() {
        SourceCoverage coverage = SourceCoverage.of(RENFE_ON_MONDAY);

        assertThat(coverage.noteReading(Instant.parse("2026-12-28T10:00:00Z"))).isTrue();
        assertThat(coverage.noteReading(Instant.parse("2026-12-28T10:59:59Z"))).isFalse();
        assertThat(coverage.noteReading(Instant.parse("2026-12-28T07:30:00Z"))).isTrue();

        assertThat(coverage.getHours()).containsExactly(7, 10);
    }

    @Test
    void shouldRejectAReadingOfAnotherDay() {
        SourceCoverage coverage = SourceCoverage.of(RENFE_ON_MONDAY);
        Instant onTuesday = Instant.parse("2026-12-29T00:00:00Z");

        assertThatThrownBy(() -> coverage.noteReading(onTuesday)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldKeepTheStoredHours() {
        assertThat(SourceCoverage.reconstitute(RENFE_ON_MONDAY, List.of(23, 0)).getHours()).containsExactly(0, 23);
    }
}
