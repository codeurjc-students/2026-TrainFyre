package es.codeurjc.students.trainfyre.statistics.domain;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.LocalDate;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StatisticKeyTest {

    private static final StatisticTarget TARGET = new MapTarget(UUID.fromString("00000000-0000-0000-0000-000000000001"));
    private static final StatisticTarget OTHER_TARGET = new LineTarget(UUID.fromString("00000000-0000-0000-0000-000000000001"), 7L);
    private static final LocalDate DAY = LocalDate.of(2026, 3, 18);

    @ParameterizedTest(name = "{0}")
    @MethodSource("nullArguments")
    void shouldThrowNullPointerExceptionWhenAnArgumentIsNull(String name, Runnable creation) {
        assertThatThrownBy(creation::run).isInstanceOf(NullPointerException.class);
    }

    static Stream<Arguments> nullArguments() {
        return Stream.of(
                Arguments.of("null target", (Runnable) () -> new StatisticKey(null, Granularity.DAY, DAY)),
                Arguments.of("null granularity", (Runnable) () -> new StatisticKey(TARGET, null, DAY)),
                Arguments.of("null periodStart", (Runnable) () -> new StatisticKey(TARGET, Granularity.DAY, null)));
    }

    @ParameterizedTest(name = "{0} of {1} is stored as {2}")
    @MethodSource("normalizedPeriodStarts")
    void shouldStoreTheStartOfThePeriodContainingTheDate(Granularity granularity, LocalDate day, LocalDate expectedStart) {
        StatisticKey key = new StatisticKey(TARGET, granularity, day);

        assertThat(key.periodStart()).isEqualTo(expectedStart);
    }

    static Stream<Arguments> normalizedPeriodStarts() {
        return Stream.of(
                Arguments.of(Granularity.DAY, DAY, DAY),
                Arguments.of(Granularity.WEEK, DAY, LocalDate.of(2026, 3, 16)),
                Arguments.of(Granularity.MONTH, DAY, LocalDate.of(2026, 3, 1)),
                Arguments.of(Granularity.YEAR, DAY, LocalDate.of(2026, 1, 1)));
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Granularity.class)
    void shouldKeepTheTargetAndTheGranularity(Granularity granularity) {
        StatisticKey key = new StatisticKey(TARGET, granularity, DAY);

        assertThat(key.target()).isEqualTo(TARGET);
        assertThat(key.granularity()).isEqualTo(granularity);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("equalKeys")
    void shouldBeEqualWhenTargetGranularityAndPeriodAreTheSame(String name, StatisticKey first, StatisticKey second) {
        assertThat(first).isEqualTo(second).hasSameHashCodeAs(second);
    }

    static Stream<Arguments> equalKeys() {
        return Stream.of(
                Arguments.of("same arguments",
                        new StatisticKey(TARGET, Granularity.DAY, DAY), new StatisticKey(TARGET, Granularity.DAY, DAY)),
                Arguments.of("two days of the same week",
                        new StatisticKey(TARGET, Granularity.WEEK, LocalDate.of(2026, 3, 16)),
                        new StatisticKey(TARGET, Granularity.WEEK, LocalDate.of(2026, 3, 22))),
                Arguments.of("two days of the same month",
                        new StatisticKey(TARGET, Granularity.MONTH, LocalDate.of(2026, 3, 1)),
                        new StatisticKey(TARGET, Granularity.MONTH, LocalDate.of(2026, 3, 31))),
                Arguments.of("two days of the same year",
                        new StatisticKey(TARGET, Granularity.YEAR, LocalDate.of(2026, 1, 1)),
                        new StatisticKey(TARGET, Granularity.YEAR, LocalDate.of(2026, 12, 31))));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("differentKeys")
    void shouldNotBeEqualWhenTargetGranularityOrPeriodDiffer(String name, StatisticKey first, StatisticKey second) {
        assertThat(first).isNotEqualTo(second);
    }

    static Stream<Arguments> differentKeys() {
        return Stream.of(
                Arguments.of("different target",
                        new StatisticKey(TARGET, Granularity.DAY, DAY), new StatisticKey(OTHER_TARGET, Granularity.DAY, DAY)),
                Arguments.of("different granularity",
                        new StatisticKey(TARGET, Granularity.DAY, DAY), new StatisticKey(TARGET, Granularity.MONTH, DAY)),
                Arguments.of("different days",
                        new StatisticKey(TARGET, Granularity.DAY, DAY), new StatisticKey(TARGET, Granularity.DAY, DAY.plusDays(1))),
                Arguments.of("consecutive weeks",
                        new StatisticKey(TARGET, Granularity.WEEK, LocalDate.of(2026, 3, 22)),
                        new StatisticKey(TARGET, Granularity.WEEK, LocalDate.of(2026, 3, 23))));
    }

    @ParameterizedTest(name = "on {0} it is {1}")
    @CsvSource({"2026-12-31, 2026-12-30", "2026-12-28, 2026-12-27", "2027-01-03, 2027-01-02", "2027-01-04, 2027-01-03", "2027-02-01, 2027-01-03"})
    void shouldTellTheLastDayOfThePeriodThatIsOver(LocalDate today, LocalDate lastDay) {
        StatisticKey week = new StatisticKey(new MapTarget(UUID.randomUUID()), Granularity.WEEK, LocalDate.of(2026, 12, 30));

        assertThat(week.lastDayOver(today)).isEqualTo(lastDay);
    }
}
