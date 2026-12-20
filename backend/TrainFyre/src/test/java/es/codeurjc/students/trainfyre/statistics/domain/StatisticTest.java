package es.codeurjc.students.trainfyre.statistics.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.statistics.IncidenceMetricsTestBuilder.anIncidenceMetrics;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StatisticTest {

    private static final StatisticTarget TARGET = new MapTarget(UUID.fromString("00000000-0000-0000-0000-000000000001"));
    private static final StatisticTarget OTHER_TARGET = new MapTarget(UUID.fromString("00000000-0000-0000-0000-000000000002"));
    private static final StatisticKey KEY = new StatisticKey(TARGET, Granularity.DAY, LocalDate.of(2026, 3, 18));

    private static final LocalDate MARCH_FIRST = LocalDate.of(2026, 3, 1);
    private static final LocalDate MARCH_LAST = LocalDate.of(2026, 3, 31);
    private static final LocalDate WEEK_FIRST = LocalDate.of(2026, 3, 16);
    private static final LocalDate WEEK_LAST = LocalDate.of(2026, 3, 22);
    private static final StatisticKey MARCH = new StatisticKey(TARGET, Granularity.MONTH, MARCH_FIRST);
    private static final StatisticKey WEEK = new StatisticKey(TARGET, Granularity.WEEK, WEEK_FIRST);
    private static final StatisticKey YEAR = new StatisticKey(TARGET, Granularity.YEAR, LocalDate.of(2026, 1, 1));

    private static final IncidenceMetrics METRICS = anIncidenceMetrics().build();
    private static final IncidenceMetrics OTHER_METRICS = anIncidenceMetrics().withLastingIncidenceCount(3).build();

    @ParameterizedTest(name = "{0}")
    @MethodSource("nullArguments")
    void shouldThrowNullPointerExceptionWhenAnArgumentIsNull(String name, StatisticKey key, IncidenceMetrics metrics) {
        assertThatThrownBy(() -> new Statistic(key, metrics)).isInstanceOf(NullPointerException.class);
    }

    static Stream<Arguments> nullArguments() {
        return Stream.of(
                Arguments.of("null key", null, anIncidenceMetrics().build()),
                Arguments.of("null metrics", KEY, null));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("nullCompactArguments")
    void shouldThrowNullPointerExceptionWhenCompactingWithNull(String name, StatisticKey parentKey, List<Statistic> children) {
        assertThatThrownBy(() -> Statistic.compact(parentKey, children)).isInstanceOf(NullPointerException.class);
    }

    static Stream<Arguments> nullCompactArguments() {
        return Stream.of(
                Arguments.of("null parent key", null, List.of(day(MARCH_FIRST))),
                Arguments.of("null children", MARCH, null),
                Arguments.of("null child", MARCH, Arrays.asList(day(MARCH_FIRST), null)));
    }

    @Test
    void shouldThrowIllegalArgumentExceptionWhenCompactingNoChildren() {
        assertThatThrownBy(() -> Statistic.compact(MARCH, List.of())).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldThrowIllegalStateExceptionWhenCompactingADay() {
        StatisticKey dayKey = new StatisticKey(TARGET, Granularity.DAY, MARCH_FIRST);

        assertThatThrownBy(() -> Statistic.compact(dayKey, List.of(day(MARCH_FIRST))))
                .isInstanceOf(IllegalStateException.class);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidChildren")
    void shouldThrowIllegalArgumentExceptionWhenAChildDoesNotBelongToTheParent(
            String name, StatisticKey parentKey, List<Statistic> children) {
        assertThatThrownBy(() -> Statistic.compact(parentKey, children)).isInstanceOf(IllegalArgumentException.class);
    }

    static Stream<Arguments> invalidChildren() {
        return Stream.of(
                Arguments.of("child of another target", MARCH, List.of(day(MARCH_FIRST),
                        new Statistic(new StatisticKey(OTHER_TARGET, Granularity.DAY, MARCH_FIRST), METRICS))),
                Arguments.of("month made of months", MARCH, List.of(
                        new Statistic(new StatisticKey(TARGET, Granularity.MONTH, MARCH_FIRST), METRICS))),
                Arguments.of("month made of weeks", MARCH, List.of(
                        new Statistic(new StatisticKey(TARGET, Granularity.WEEK, MARCH_FIRST), METRICS))),
                Arguments.of("year made of days", YEAR, List.of(day(MARCH_FIRST))),
                Arguments.of("week made of months", WEEK, List.of(
                        new Statistic(new StatisticKey(TARGET, Granularity.MONTH, MARCH_FIRST), METRICS))),
                Arguments.of("day before the month", MARCH, List.of(day(MARCH_FIRST.minusDays(1)))),
                Arguments.of("day after the month", MARCH, List.of(day(MARCH_LAST.plusDays(1)))),
                Arguments.of("day after the week", WEEK, List.of(day(WEEK_LAST.plusDays(1)))),
                Arguments.of("month before the year", YEAR, List.of(month(LocalDate.of(2025, 12, 1)))),
                Arguments.of("month after the year", YEAR, List.of(month(LocalDate.of(2027, 1, 1)))),
                Arguments.of("the same day twice", MARCH, List.of(day(MARCH_FIRST), day(MARCH_FIRST))));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("validChildren")
    void shouldCompactTheMetricsOfTheChildrenWhenTheyBelongToTheParent(
            String name, StatisticKey parentKey, List<Statistic> children, IncidenceMetrics expected) {
        Statistic compacted = Statistic.compact(parentKey, children);

        assertThat(compacted.key()).isEqualTo(parentKey);
        assertThat(compacted.metrics()).isEqualTo(expected);
    }

    static Stream<Arguments> validChildren() {
        return Stream.of(
                Arguments.of("a single day", MARCH, List.of(day(MARCH_FIRST)), METRICS),
                Arguments.of("two days with a gap between them", MARCH,
                        List.of(day(MARCH_FIRST, METRICS), day(MARCH_FIRST.plusDays(10), OTHER_METRICS)),
                        METRICS.merge(OTHER_METRICS)),
                Arguments.of("the first and the last day of the month", MARCH,
                        List.of(day(MARCH_FIRST, METRICS), day(MARCH_LAST, OTHER_METRICS)),
                        METRICS.merge(OTHER_METRICS)),
                Arguments.of("the same days in another order", MARCH,
                        List.of(day(MARCH_LAST, OTHER_METRICS), day(MARCH_FIRST, METRICS)),
                        METRICS.merge(OTHER_METRICS)),
                Arguments.of("seven days of a week", WEEK, daysOf(WEEK_FIRST, 7), sevenTimes(METRICS)),
                Arguments.of("the first and the last month of a year", YEAR,
                        List.of(month(LocalDate.of(2026, 1, 1)), month(LocalDate.of(2026, 12, 1))),
                        METRICS.merge(METRICS)));
    }

    @Test
    void shouldKeepTheKeyAndTheMetrics() {
        IncidenceMetrics metrics = anIncidenceMetrics().build();

        Statistic statistic = new Statistic(KEY, metrics);

        assertThat(statistic.key()).isEqualTo(KEY);
        assertThat(statistic.metrics()).isEqualTo(metrics);
    }

    private static Statistic day(LocalDate day) {
        return day(day, METRICS);
    }

    private static Statistic day(LocalDate day, IncidenceMetrics metrics) {
        return new Statistic(new StatisticKey(TARGET, Granularity.DAY, day), metrics);
    }

    private static Statistic month(LocalDate firstDay) {
        return new Statistic(new StatisticKey(TARGET, Granularity.MONTH, firstDay), METRICS);
    }

    private static List<Statistic> daysOf(LocalDate firstDay, int count) {
        return firstDay.datesUntil(firstDay.plusDays(count)).map(StatisticTest::day).toList();
    }

    private static IncidenceMetrics sevenTimes(IncidenceMetrics metrics) {
        IncidenceMetrics total = IncidenceMetrics.empty();
        for (int i = 0; i < 7; i++) {
            total = total.merge(metrics);
        }
        return total;
    }
}
