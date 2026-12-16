package es.codeurjc.students.trainfyre.statistics.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.LocalDate;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GranularityTest {

    @ParameterizedTest(name = "{0} of {1} starts on {2}")
    @MethodSource("periodStarts")
    void shouldReturnFirstDayOfThePeriodContainingTheDate(Granularity granularity, LocalDate date, LocalDate expectedStart) {
        assertThat(granularity.periodStart(date)).isEqualTo(expectedStart);
    }

    static Stream<Arguments> periodStarts() {
        return Stream.of(
                Arguments.of(Granularity.DAY, LocalDate.of(2026, 3, 18), LocalDate.of(2026, 3, 18)),
                Arguments.of(Granularity.WEEK, LocalDate.of(2026, 3, 18), LocalDate.of(2026, 3, 16)),
                Arguments.of(Granularity.WEEK, LocalDate.of(2026, 3, 16), LocalDate.of(2026, 3, 16)),
                Arguments.of(Granularity.WEEK, LocalDate.of(2026, 3, 22), LocalDate.of(2026, 3, 16)),
                Arguments.of(Granularity.WEEK, LocalDate.of(2026, 1, 1), LocalDate.of(2025, 12, 29)),
                Arguments.of(Granularity.MONTH, LocalDate.of(2026, 3, 18), LocalDate.of(2026, 3, 1)),
                Arguments.of(Granularity.MONTH, LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 1)),
                Arguments.of(Granularity.MONTH, LocalDate.of(2026, 2, 28), LocalDate.of(2026, 2, 1)),
                Arguments.of(Granularity.YEAR, LocalDate.of(2026, 3, 18), LocalDate.of(2026, 1, 1)),
                Arguments.of(Granularity.YEAR, LocalDate.of(2026, 12, 31), LocalDate.of(2026, 1, 1)));
    }

    @ParameterizedTest(name = "{0} rejects a null date for the period start")
    @EnumSource(Granularity.class)
    void shouldThrowNullPointerExceptionWhenPeriodStartDateIsNull(Granularity granularity) {
        assertThatThrownBy(() -> granularity.periodStart(null)).isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest(name = "{0} of {1} ends on {2}")
    @MethodSource("periodEnds")
    void shouldReturnLastDayOfThePeriodContainingTheDate(Granularity granularity, LocalDate date, LocalDate expectedEnd) {
        assertThat(granularity.periodEnd(date)).isEqualTo(expectedEnd);
    }

    static Stream<Arguments> periodEnds() {
        return Stream.of(
                Arguments.of(Granularity.DAY, LocalDate.of(2026, 3, 18), LocalDate.of(2026, 3, 18)),
                Arguments.of(Granularity.WEEK, LocalDate.of(2026, 3, 16), LocalDate.of(2026, 3, 22)),
                Arguments.of(Granularity.WEEK, LocalDate.of(2026, 3, 18), LocalDate.of(2026, 3, 22)),
                Arguments.of(Granularity.WEEK, LocalDate.of(2026, 3, 22), LocalDate.of(2026, 3, 22)),
                Arguments.of(Granularity.WEEK, LocalDate.of(2025, 12, 29), LocalDate.of(2026, 1, 4)),
                Arguments.of(Granularity.MONTH, LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 31)),
                Arguments.of(Granularity.MONTH, LocalDate.of(2026, 4, 18), LocalDate.of(2026, 4, 30)),
                Arguments.of(Granularity.MONTH, LocalDate.of(2026, 2, 10), LocalDate.of(2026, 2, 28)),
                Arguments.of(Granularity.MONTH, LocalDate.of(2028, 2, 10), LocalDate.of(2028, 2, 29)),
                Arguments.of(Granularity.YEAR, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31)),
                Arguments.of(Granularity.YEAR, LocalDate.of(2026, 6, 18), LocalDate.of(2026, 12, 31)));
    }

    @ParameterizedTest(name = "{0} rejects a null date for the period end")
    @EnumSource(Granularity.class)
    void shouldThrowNullPointerExceptionWhenPeriodEndDateIsNull(Granularity granularity) {
        assertThatThrownBy(() -> granularity.periodEnd(null)).isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest(name = "on {1} the last {0} over starts on {2}")
    @MethodSource("lastPeriodsOver")
    void shouldReturnTheFirstDayOfTheLastPeriodThatIsOver(Granularity granularity, LocalDate today, LocalDate expectedStart) {
        assertThat(granularity.lastPeriodOver(today)).isEqualTo(expectedStart);
    }

    static Stream<Arguments> lastPeriodsOver() {
        return Stream.of(
                Arguments.of(Granularity.DAY, LocalDate.of(2026, 3, 23), LocalDate.of(2026, 3, 22)),
                Arguments.of(Granularity.WEEK, LocalDate.of(2026, 3, 23), LocalDate.of(2026, 3, 16)),
                Arguments.of(Granularity.WEEK, LocalDate.of(2026, 3, 22), LocalDate.of(2026, 3, 9)),
                Arguments.of(Granularity.MONTH, LocalDate.of(2026, 4, 1), LocalDate.of(2026, 3, 1)),
                Arguments.of(Granularity.MONTH, LocalDate.of(2026, 3, 31), LocalDate.of(2026, 2, 1)),
                Arguments.of(Granularity.YEAR, LocalDate.of(2026, 1, 1), LocalDate.of(2025, 1, 1)),
                Arguments.of(Granularity.YEAR, LocalDate.of(2025, 12, 31), LocalDate.of(2024, 1, 1)));
    }

    @ParameterizedTest(name = "{0} rejects a null day for the last period over")
    @EnumSource(Granularity.class)
    void shouldThrowNullPointerExceptionWhenLastPeriodOverDayIsNull(Granularity granularity) {
        assertThatThrownBy(() -> granularity.lastPeriodOver(null)).isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest(name = "{0} is built from {1}")
    @MethodSource("sources")
    void shouldReturnTheGranularityItIsBuiltFrom(Granularity granularity, Granularity expectedSource) {
        assertThat(granularity.source()).isEqualTo(expectedSource);
    }

    static Stream<Arguments> sources() {
        return Stream.of(
                Arguments.of(Granularity.WEEK, Granularity.DAY),
                Arguments.of(Granularity.MONTH, Granularity.DAY),
                Arguments.of(Granularity.YEAR, Granularity.MONTH));
    }

    @Test
    void shouldThrowIllegalStateExceptionWhenDayHasNoSource() {
        assertThatThrownBy(Granularity.DAY::source).isInstanceOf(IllegalStateException.class);
    }
}
