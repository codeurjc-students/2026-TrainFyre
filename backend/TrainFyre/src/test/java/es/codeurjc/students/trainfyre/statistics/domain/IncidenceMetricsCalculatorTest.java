package es.codeurjc.students.trainfyre.statistics.domain;

import es.codeurjc.students.trainfyre.common.domain.Occurrence;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.statistics.IncidenceTestBuilder.anIncidence;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class IncidenceMetricsCalculatorTest {

    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");
    private static final LocalDate DAY = LocalDate.of(2026, 3, 18);
    private static final int WEDNESDAY = 2;

    @ParameterizedTest(name = "{0}")
    @MethodSource("nullArguments")
    void shouldThrowNullPointerExceptionWhenAnArgumentIsNull(String name, Executable calculation) {
        assertThatThrownBy(calculation::execute).isInstanceOf(NullPointerException.class);
    }

    static Stream<Arguments> nullArguments() {
        return Stream.of(
                Arguments.of("null incidences", (Executable) () -> IncidenceMetricsCalculator.calculate(null, DAY, MADRID)),
                Arguments.of("null incidence", (Executable) () -> IncidenceMetricsCalculator.calculate(Arrays.asList(lasting("2026-03-18T10:00:00+01:00", 60), null), DAY, MADRID)),
                Arguments.of("null day", (Executable) () -> IncidenceMetricsCalculator.calculate(List.of(), null, MADRID)),
                Arguments.of("null zone", (Executable) () -> IncidenceMetricsCalculator.calculate(List.of(), DAY, null)));
    }

    @Test
    void shouldGiveEmptyMetricsWhenThereAreNoIncidences() {
        assertThat(calculate()).isEqualTo(IncidenceMetrics.empty());
    }

    @Test
    void shouldGiveEmptyMetricsWhenNoIncidenceTouchesTheDay() {
        IncidenceMetrics metrics = calculate(
                lasting("2026-03-17T10:00:00+01:00", 60),
                lasting("2026-03-17T23:00:00+01:00", 60),
                lasting("2026-03-19T00:00:00+01:00", 60));

        assertThat(metrics).isEqualTo(IncidenceMetrics.empty());
    }

    @Test
    void shouldCountTheIncidencesThatStartOnTheDayBySeverityAndCause() {
        IncidenceMetrics metrics = calculate(
                incidence("2026-03-18T10:00:00+01:00", 60, Severity.HIGH, Cause.STRIKE),
                incidence("2026-03-18T12:00:00+01:00", 30, Severity.HIGH, Cause.WEATHER),
                incidence("2026-03-18T14:00:00+01:00", 0, Severity.INFORMATIONAL, Cause.WEATHER));

        assertThat(metrics.incidenceCount()).isEqualTo(3);
        assertThat(metrics.countBySeverity()).containsEntry(Severity.HIGH, 2).containsEntry(Severity.INFORMATIONAL, 1)
                .containsEntry(Severity.CRITICAL, 0).hasSize(Severity.values().length);
        assertThat(metrics.countByCause()).containsEntry(Cause.STRIKE, 1).containsEntry(Cause.WEATHER, 2)
                .containsEntry(Cause.OTHER, 0).hasSize(Cause.values().length);
    }

    @Test
    void shouldCountAnIncidenceOnTheDayItStartsInTheZoneOfTheMap() {
        IncidenceMetrics metrics = calculate(
                lasting("2026-03-17T23:30:00Z", 30),
                lasting("2026-03-18T23:30:00Z", 30));

        assertThat(metrics.incidenceCount()).isEqualTo(1);
        assertThat(metrics.countByStartHour().get(0)).isEqualTo(1);
    }

    @Test
    void shouldNotCountInTheHistogramsNorTheLastingCountTheIncidencesWithoutDuration() {
        IncidenceMetrics metrics = calculate(
                incidence("2026-03-18T10:00:00+01:00", 0, Severity.INFORMATIONAL, Cause.OTHER),
                lasting("2026-03-18T11:00:00+01:00", 60));

        assertThat(metrics.incidenceCount()).isEqualTo(2);
        assertThat(metrics.lastingIncidenceCount()).isEqualTo(1);
        assertThat(metrics.countByStartHour().stream().mapToInt(Integer::intValue).sum()).isEqualTo(1);
        assertThat(metrics.countByWeekday().stream().mapToInt(Integer::intValue).sum()).isEqualTo(1);
    }

    @Test
    void shouldCountTheHourAndTheWeekdayOfTheStartInTheZoneOfTheMap() {
        IncidenceMetrics metrics = calculate(
                lasting("2026-03-18T09:30:00Z", 60),
                lasting("2026-03-18T09:50:00Z", 10),
                lasting("2026-03-18T15:00:00+01:00", 10));

        assertThat(metrics.countByStartHour().get(10)).isEqualTo(2);
        assertThat(metrics.countByStartHour().get(15)).isEqualTo(1);
        assertThat(metrics.countByWeekday().get(WEDNESDAY)).isEqualTo(3);
    }

    @Test
    void shouldAddTheDurationsAndKeepTheLongestOfTheIncidencesOfTheDay() {
        IncidenceMetrics metrics = calculate(
                lasting("2026-03-18T08:00:00+01:00", 60),
                lasting("2026-03-18T12:00:00+01:00", 120),
                lasting("2026-03-18T20:00:00+01:00", 30));

        assertThat(metrics.totalDuration()).isEqualTo(Duration.ofMinutes(210));
        assertThat(metrics.longestIncidence()).isEqualTo(Duration.ofMinutes(120));
        assertThat(metrics.affectedTime()).isEqualTo(Duration.ofMinutes(210));
    }

    @Test
    void shouldCountOnlyTheTimeInsideTheDayOfAnIncidenceThatContinuesTheNextDay() {
        IncidenceMetrics metrics = calculate(lasting("2026-03-18T22:00:00+01:00", 240));

        assertThat(metrics.incidenceCount()).isEqualTo(1);
        assertThat(metrics.totalDuration()).isEqualTo(Duration.ofHours(2));
        assertThat(metrics.longestIncidence()).isEqualTo(Duration.ofHours(2));
        assertThat(metrics.affectedTime()).isEqualTo(Duration.ofHours(2));
    }

    @Test
    void shouldCountAnIncidenceThatStartedTheDayBeforeButNotInTheHistogramsOfTheStart() {
        IncidenceMetrics metrics = calculate(incidence("2026-03-17T22:00:00+01:00", 240, Severity.HIGH, Cause.STRIKE));

        assertThat(metrics.incidenceCount()).isEqualTo(1);
        assertThat(metrics.lastingIncidenceCount()).isEqualTo(1);
        assertThat(metrics.countBySeverity()).containsEntry(Severity.HIGH, 1);
        assertThat(metrics.countByCause()).containsEntry(Cause.STRIKE, 1);
        assertThat(metrics.countByStartHour().stream().mapToInt(Integer::intValue).sum()).isZero();
        assertThat(metrics.countByWeekday().stream().mapToInt(Integer::intValue).sum()).isZero();
        assertThat(metrics.totalDuration()).isEqualTo(Duration.ofHours(2));
        assertThat(metrics.longestIncidence()).isEqualTo(Duration.ofHours(2));
        assertThat(metrics.affectedTime()).isEqualTo(Duration.ofHours(2));
    }

    @Test
    void shouldCountAnIncidenceOnEveryDayItOccupiesAndItsStartOnlyOnTheDayItStarts() {
        IncidenceDetails threeDays = lasting("2026-03-17T20:00:00+01:00", 3 * 24 * 60);

        IncidenceMetrics firstDay = IncidenceMetricsCalculator.calculate(List.of(threeDays), LocalDate.of(2026, 3, 17), MADRID);
        IncidenceMetrics secondDay = IncidenceMetricsCalculator.calculate(List.of(threeDays), LocalDate.of(2026, 3, 18), MADRID);
        IncidenceMetrics lastDay = IncidenceMetricsCalculator.calculate(List.of(threeDays), LocalDate.of(2026, 3, 20), MADRID);
        IncidenceMetrics afterwards = IncidenceMetricsCalculator.calculate(List.of(threeDays), LocalDate.of(2026, 3, 21), MADRID);

        assertThat(firstDay.incidenceCount()).isEqualTo(1);
        assertThat(firstDay.countByStartHour().get(20)).isEqualTo(1);
        assertThat(secondDay.incidenceCount()).isEqualTo(1);
        assertThat(secondDay.lastingIncidenceCount()).isEqualTo(1);
        assertThat(secondDay.countByStartHour().stream().mapToInt(Integer::intValue).sum()).isZero();
        assertThat(lastDay.incidenceCount()).isEqualTo(1);
        assertThat(lastDay.totalDuration()).isEqualTo(Duration.ofHours(20));
        assertThat(afterwards.incidenceCount()).isZero();
    }

    @Test
    void shouldNotCountANoticeWithoutDurationOnTheDaysAfterItStarted() {
        IncidenceDetails notice = incidence("2026-03-17T10:00:00+01:00", 0, Severity.INFORMATIONAL, Cause.OTHER);

        assertThat(calculate(notice).incidenceCount()).isZero();
    }

    @Test
    void shouldCountANoticeThatLastsOnEveryDayItOccupiesButNeverAsAffectedTime() {
        IncidenceDetails notice = incidence("2026-03-17T10:00:00+01:00", 3 * 24 * 60, Severity.INFORMATIONAL, Cause.HOLIDAY);

        IncidenceMetrics firstDay = IncidenceMetricsCalculator.calculate(List.of(notice), DAY.minusDays(1), MADRID);
        IncidenceMetrics secondDay = calculate(notice);

        assertThat(List.of(firstDay, secondDay)).allSatisfy(metrics -> {
            assertThat(metrics.incidenceCount()).isEqualTo(1);
            assertThat(metrics.countBySeverity()).containsEntry(Severity.INFORMATIONAL, 1);
            assertThat(metrics.lastingIncidenceCount()).isZero();
            assertThat(metrics.countByStartHour()).containsOnly(0);
            assertThat(metrics.countByWeekday()).containsOnly(0);
            assertThat(metrics.totalDuration()).isZero();
            assertThat(metrics.longestIncidence()).isZero();
            assertThat(metrics.affectedTime()).isZero();
        });
    }

    @Test
    void shouldCountTheDayAnIncidenceOccupiedWhetherOrNotItsEndIsKnown() {
        ZonedDateTime start = ZonedDateTime.parse("2026-03-17T20:00:00+01:00");
        IncidenceDetails knownEnd = occurring(new Occurrence(start, Duration.ofDays(3), false));
        IncidenceDetails unknownEnd = occurring(new Occurrence(start, Duration.ofDays(3), true));

        IncidenceMetrics metrics = calculate(unknownEnd);

        assertThat(metrics.incidenceCount()).isEqualTo(1);
        assertThat(metrics.affectedTime()).isEqualTo(Duration.ofHours(24));
        assertThat(metrics).isEqualTo(calculate(knownEnd));
    }

    @Test
    void shouldCountAtMostTwentyFourHoursOfAnIncidenceThatCoversTheWholeDay() {
        IncidenceMetrics metrics = calculate(lasting("2026-03-17T20:00:00+01:00", 3 * 24 * 60));

        assertThat(metrics.totalDuration()).isEqualTo(Duration.ofHours(24));
        assertThat(metrics.longestIncidence()).isEqualTo(Duration.ofHours(24));
        assertThat(metrics.affectedTime()).isEqualTo(Duration.ofHours(24));
    }

    @Test
    void shouldCountTwentyThreeHoursOnTheDayTheClocksGoForward() {
        IncidenceMetrics metrics = IncidenceMetricsCalculator.calculate(
                List.of(lasting("2026-03-28T20:00:00+01:00", 3 * 24 * 60)), LocalDate.of(2026, 3, 29), MADRID);

        assertThat(metrics.totalDuration()).isEqualTo(Duration.ofHours(23));
    }

    @Test
    void shouldCountOverlappingTimeOnceInTheAffectedTime() {
        IncidenceMetrics metrics = calculate(
                lasting("2026-03-18T10:00:00+01:00", 120),
                lasting("2026-03-18T11:00:00+01:00", 120),
                lasting("2026-03-18T11:30:00+01:00", 15),
                lasting("2026-03-18T18:00:00+01:00", 60));

        assertThat(metrics.totalDuration()).isEqualTo(Duration.ofMinutes(315));
        assertThat(metrics.longestIncidence()).isEqualTo(Duration.ofMinutes(120));
        assertThat(metrics.affectedTime()).isEqualTo(Duration.ofMinutes(240));
    }

    @Test
    void shouldNotCountAnIncidenceThatEndsExactlyWhenTheDayStarts() {
        IncidenceMetrics metrics = calculate(lasting("2026-03-17T23:00:00+01:00", 60));

        assertThat(metrics.incidenceCount()).isZero();
        assertThat(metrics.totalDuration()).isEqualTo(Duration.ZERO);
    }

    private static IncidenceMetrics calculate(IncidenceDetails... incidences) {
        return IncidenceMetricsCalculator.calculate(List.of(incidences), DAY, MADRID);
    }

    private static IncidenceDetails lasting(String start, int minutes) {
        return incidence(start, minutes, Severity.MODERATE, Cause.OTHER);
    }

    private static IncidenceDetails occurring(Occurrence occurrence) {
        return anIncidence()
                .withOccurrence(occurrence)
                .withClassification(new Classification(Severity.MODERATE, Cause.OTHER))
                .build()
                .getIncidenceDetails();
    }

    private static IncidenceDetails incidence(String start, int minutes, Severity severity, Cause cause) {
        return anIncidence()
                .withOccurrence(new Occurrence(ZonedDateTime.parse(start), Duration.ofMinutes(minutes)))
                .withClassification(new Classification(severity, cause))
                .build()
                .getIncidenceDetails();
    }
}
