package es.codeurjc.students.trainfyre.statistics.domain;

import es.codeurjc.students.trainfyre.statistics.IncidenceMetricsTestBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.statistics.domain.IncidenceMetrics.DAYS_PER_WEEK;
import static es.codeurjc.students.trainfyre.statistics.domain.IncidenceMetrics.HOURS_PER_DAY;
import static es.codeurjc.students.trainfyre.statistics.IncidenceMetricsTestBuilder.anIncidenceMetrics;
import static es.codeurjc.students.trainfyre.statistics.IncidenceMetricsTestBuilder.defaultCountByCause;
import static es.codeurjc.students.trainfyre.statistics.IncidenceMetricsTestBuilder.defaultCountBySeverity;
import static es.codeurjc.students.trainfyre.statistics.IncidenceMetricsTestBuilder.defaultCountByStartHour;
import static es.codeurjc.students.trainfyre.statistics.IncidenceMetricsTestBuilder.defaultCountByWeekday;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class IncidenceMetricsTest {

    private static final int FIRST_HOUR = 0;
    private static final int FIRST_WEEKDAY = 0;
    private static final Duration ONE_MINUTE = Duration.ofMinutes(1);
    private static final Duration LONGEST = Duration.ofMinutes(60);
    private static final Duration AFFECTED = Duration.ofMinutes(90);
    private static final Duration TOTAL = Duration.ofMinutes(120);

    @ParameterizedTest(name = "{0}")
    @MethodSource("nullArguments")
    void shouldThrowNullPointerExceptionWhenAnArgumentIsNull(String name, Executable creation) {
        assertThatThrownBy(creation::execute).isInstanceOf(NullPointerException.class);
    }

    static Stream<Arguments> nullArguments() {
        return Stream.of(
                Arguments.of("null countBySeverity", (Executable) anIncidenceMetrics().withCountBySeverity(null)::build),
                Arguments.of("null countByCause", (Executable) anIncidenceMetrics().withCountByCause(null)::build),
                Arguments.of("null countByStartHour", (Executable) anIncidenceMetrics().withCountByStartHour(null)::build),
                Arguments.of("null countByWeekday", (Executable) anIncidenceMetrics().withCountByWeekday(null)::build),
                Arguments.of("null totalDuration", (Executable) anIncidenceMetrics().withTotalDuration(null)::build),
                Arguments.of("null longestIncidence", (Executable) anIncidenceMetrics().withLongestIncidence(null)::build),
                Arguments.of("null affectedTime", (Executable) anIncidenceMetrics().withAffectedTime(null)::build));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("nullEntries")
    void shouldThrowNullPointerExceptionWhenAMapOrListHoldsNull(String name, Executable creation) {
        assertThatThrownBy(creation::execute).isInstanceOf(NullPointerException.class);
    }

    static Stream<Arguments> nullEntries() {
        return Stream.of(
                Arguments.of("null severity key", (Executable) anIncidenceMetrics()
                        .withCountBySeverity(replacing(defaultCountBySeverity(), null, 1))::build),
                Arguments.of("null severity count", (Executable) anIncidenceMetrics()
                        .withCountBySeverity(replacing(defaultCountBySeverity(), Severity.HIGH, null))::build),
                Arguments.of("null cause key", (Executable) anIncidenceMetrics()
                        .withCountByCause(replacing(defaultCountByCause(), null, 1))::build),
                Arguments.of("null cause count", (Executable) anIncidenceMetrics()
                        .withCountByCause(replacing(defaultCountByCause(), Cause.WEATHER, null))::build),
                Arguments.of("null hour count", (Executable) anIncidenceMetrics()
                        .withCountByStartHour(replacing(defaultCountByStartHour(), FIRST_HOUR, null))::build),
                Arguments.of("null weekday count", (Executable) anIncidenceMetrics()
                        .withCountByWeekday(replacing(defaultCountByWeekday(), FIRST_WEEKDAY, null))::build));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("incompleteCollections")
    void shouldThrowIllegalArgumentExceptionWhenAMapMissesAKeyOrAListHasTheWrongSize(String name, Executable creation) {
        assertThatThrownBy(creation::execute).isInstanceOf(IllegalArgumentException.class);
    }

    static Stream<Arguments> incompleteCollections() {
        Map<Severity, Integer> withoutSeverity = defaultCountBySeverity();
        withoutSeverity.remove(Severity.CRITICAL);
        Map<Cause, Integer> withoutCause = defaultCountByCause();
        withoutCause.remove(Cause.HOLIDAY);

        return Stream.of(
                Arguments.of("severity missing", (Executable) anIncidenceMetrics().withCountBySeverity(withoutSeverity)::build),
                Arguments.of("cause missing", (Executable) anIncidenceMetrics().withCountByCause(withoutCause)::build),
                Arguments.of("hours: one too few", (Executable) anIncidenceMetrics()
                        .withCountByStartHour(zeroes(HOURS_PER_DAY - 1))::build),
                Arguments.of("hours: one too many", (Executable) anIncidenceMetrics()
                        .withCountByStartHour(zeroes(HOURS_PER_DAY + 1))::build),
                Arguments.of("hours: empty", (Executable) anIncidenceMetrics().withCountByStartHour(List.of())::build),
                Arguments.of("weekdays: one too few", (Executable) anIncidenceMetrics()
                        .withCountByWeekday(zeroes(DAYS_PER_WEEK - 1))::build),
                Arguments.of("weekdays: one too many", (Executable) anIncidenceMetrics()
                        .withCountByWeekday(zeroes(DAYS_PER_WEEK + 1))::build),
                Arguments.of("weekdays: empty", (Executable) anIncidenceMetrics().withCountByWeekday(List.of())::build));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("negativeValues")
    void shouldThrowIllegalArgumentExceptionWhenAValueIsNegative(String name, Executable creation) {
        assertThatThrownBy(creation::execute).isInstanceOf(IllegalArgumentException.class);
    }

    static Stream<Arguments> negativeValues() {
        return Stream.of(
                Arguments.of("negative incidenceCount", (Executable) anIncidenceMetrics().withIncidenceCount(-1)::build),
                Arguments.of("negative lastingIncidenceCount", (Executable) anIncidenceMetrics().withLastingIncidenceCount(-1)::build),
                Arguments.of("negative severity count", (Executable) anIncidenceMetrics()
                        .withCountBySeverity(replacing(defaultCountBySeverity(), Severity.CRITICAL, -1))::build),
                Arguments.of("negative cause count", (Executable) anIncidenceMetrics()
                        .withCountByCause(replacing(defaultCountByCause(), Cause.HOLIDAY, -1))::build),
                Arguments.of("negative hour count", (Executable) anIncidenceMetrics()
                        .withCountByStartHour(replacing(defaultCountByStartHour(), FIRST_HOUR, -1))::build),
                Arguments.of("negative weekday count", (Executable) anIncidenceMetrics()
                        .withCountByWeekday(replacing(defaultCountByWeekday(), FIRST_WEEKDAY, -1))::build),
                Arguments.of("negative longestIncidence", (Executable) anIncidenceMetrics()
                        .withLongestIncidence(ONE_MINUTE.negated())::build),
                Arguments.of("negative affectedTime", (Executable) anIncidenceMetrics()
                        .withAffectedTime(ONE_MINUTE.negated())::build),
                Arguments.of("negative totalDuration", (Executable) anIncidenceMetrics()
                        .withTotalDuration(ONE_MINUTE.negated())::build));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("inconsistentValues")
    void shouldThrowIllegalArgumentExceptionWhenTheValuesContradictEachOther(String name, Executable creation) {
        assertThatThrownBy(creation::execute).isInstanceOf(IllegalArgumentException.class);
    }

    static Stream<Arguments> inconsistentValues() {
        return Stream.of(
                Arguments.of("more lasting incidences than incidences", (Executable) anIncidenceMetrics()
                        .withLastingIncidenceCount(6)::build),
                Arguments.of("severities add up to more than incidenceCount", (Executable) anIncidenceMetrics()
                        .withCountBySeverity(replacing(defaultCountBySeverity(), Severity.CRITICAL, 1))::build),
                Arguments.of("severities add up to less than incidenceCount", (Executable) anIncidenceMetrics()
                        .withIncidenceCount(6)::build),
                Arguments.of("causes add up to more than incidenceCount", (Executable) anIncidenceMetrics()
                        .withCountByCause(replacing(defaultCountByCause(), Cause.OTHER, 1))::build),
                Arguments.of("causes add up to less than incidenceCount", (Executable) anIncidenceMetrics()
                        .withCountByCause(replacing(defaultCountByCause(), Cause.STRIKE, 0))::build),
                Arguments.of("longest incidence longer than the affected time", (Executable) anIncidenceMetrics()
                        .withLongestIncidence(AFFECTED.plus(ONE_MINUTE))::build),
                Arguments.of("affected time longer than the total duration", (Executable) anIncidenceMetrics()
                        .withAffectedTime(TOTAL.plus(ONE_MINUTE))::build));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("boundaryValues")
    void shouldAcceptTheBoundariesOfEveryRule(String name, IncidenceMetrics metrics) {
        assertThat(metrics).isNotNull();
    }

    static Stream<Arguments> boundaryValues() {
        return Stream.of(
                Arguments.of("every incidence lasts", anIncidenceMetrics().withLastingIncidenceCount(5).build()),
                Arguments.of("no incidence lasts", anIncidenceMetrics().withLastingIncidenceCount(0).build()),
                Arguments.of("longest = affected = total", anIncidenceMetrics()
                        .withLongestIncidence(LONGEST).withAffectedTime(LONGEST).withTotalDuration(LONGEST).build()),
                Arguments.of("no durations", anIncidenceMetrics().withLongestIncidence(Duration.ZERO)
                        .withAffectedTime(Duration.ZERO).withTotalDuration(Duration.ZERO).build()),
                Arguments.of("nothing happened", zeroMetrics()));
    }

    @Test
    void shouldAcceptHourAndWeekdayCountsThatAddUpToLessThanIncidenceCount() {
        IncidenceMetrics metrics = anIncidenceMetrics().build();

        assertThat(metrics.countByStartHour()).hasSize(HOURS_PER_DAY).containsExactlyElementsOf(defaultCountByStartHour());
        assertThat(metrics.countByWeekday()).hasSize(DAYS_PER_WEEK).containsExactlyElementsOf(defaultCountByWeekday());
        assertThat(metrics.countByStartHour().stream().mapToInt(Integer::intValue).sum()).isLessThan(metrics.incidenceCount());
    }

    @Test
    void shouldKeepEveryValue() {
        IncidenceMetrics metrics = anIncidenceMetrics().build();

        assertThat(metrics.incidenceCount()).isEqualTo(5);
        assertThat(metrics.countBySeverity()).isEqualTo(defaultCountBySeverity());
        assertThat(metrics.countByCause()).isEqualTo(defaultCountByCause());
        assertThat(metrics.lastingIncidenceCount()).isEqualTo(4);
        assertThat(metrics.totalDuration()).isEqualTo(TOTAL);
        assertThat(metrics.longestIncidence()).isEqualTo(LONGEST);
        assertThat(metrics.affectedTime()).isEqualTo(AFFECTED);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("sourcesModifiedAfterCreation")
    void shouldKeepItsOwnCopyWhenTheSourceIsModifiedAfterCreation(String name, Executable check) throws Throwable {
        check.execute();
    }

    static Stream<Arguments> sourcesModifiedAfterCreation() {
        return Stream.of(
                Arguments.of("countBySeverity", keepsItsCopy(defaultCountBySeverity(), defaultCountBySeverity(),
                        anIncidenceMetrics()::withCountBySeverity, source -> source.put(Severity.HIGH, 99),
                        IncidenceMetrics::countBySeverity)),
                Arguments.of("countByCause", keepsItsCopy(defaultCountByCause(), defaultCountByCause(),
                        anIncidenceMetrics()::withCountByCause, source -> source.put(Cause.WEATHER, 99),
                        IncidenceMetrics::countByCause)),
                Arguments.of("countByStartHour", keepsItsCopy(defaultCountByStartHour(), defaultCountByStartHour(),
                        anIncidenceMetrics()::withCountByStartHour, source -> source.set(FIRST_HOUR, 99),
                        IncidenceMetrics::countByStartHour)),
                Arguments.of("countByWeekday", keepsItsCopy(defaultCountByWeekday(), defaultCountByWeekday(),
                        anIncidenceMetrics()::withCountByWeekday, source -> source.set(FIRST_WEEKDAY, 99),
                        IncidenceMetrics::countByWeekday)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("modificationsOfTheMetrics")
    void shouldRejectModificationsThroughItsGetters(String name, Executable modification) {
        assertThatThrownBy(modification::execute).isInstanceOf(UnsupportedOperationException.class);
    }

    static Stream<Arguments> modificationsOfTheMetrics() {
        IncidenceMetrics metrics = anIncidenceMetrics().build();

        return Stream.of(
                Arguments.of("countBySeverity", (Executable) () -> metrics.countBySeverity().put(Severity.HIGH, 99)),
                Arguments.of("countByCause", (Executable) () -> metrics.countByCause().put(Cause.WEATHER, 99)),
                Arguments.of("countByStartHour", (Executable) () -> metrics.countByStartHour().set(FIRST_HOUR, 99)),
                Arguments.of("countByWeekday", (Executable) () -> metrics.countByWeekday().set(FIRST_WEEKDAY, 99)));
    }

    @Test
    void shouldBeEqualWhenAllValuesAreEqual() {
        IncidenceMetrics first = anIncidenceMetrics().build();
        IncidenceMetrics second = anIncidenceMetrics().build();

        assertThat(first).isEqualTo(second).hasSameHashCodeAs(second);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("differentMetrics")
    void shouldNotBeEqualWhenAValueDiffers(String name, IncidenceMetrics other) {
        assertThat(anIncidenceMetrics().build()).isNotEqualTo(other);
    }

    static Stream<Arguments> differentMetrics() {
        return Stream.of(
                Arguments.of("lastingIncidenceCount", anIncidenceMetrics().withLastingIncidenceCount(3).build()),
                Arguments.of("countByStartHour", anIncidenceMetrics()
                        .withCountByStartHour(replacing(defaultCountByStartHour(), FIRST_HOUR, 1)).build()),
                Arguments.of("totalDuration", anIncidenceMetrics().withTotalDuration(TOTAL.plus(ONE_MINUTE)).build()));
    }

    @Test
    void shouldHaveNoIncidencesNorDurationsWhenEmpty() {
        IncidenceMetrics metrics = IncidenceMetrics.empty();

        assertThat(metrics.incidenceCount()).isZero();
        assertThat(metrics.lastingIncidenceCount()).isZero();
        assertThat(metrics.totalDuration()).isEqualTo(Duration.ZERO);
        assertThat(metrics.longestIncidence()).isEqualTo(Duration.ZERO);
        assertThat(metrics.affectedTime()).isEqualTo(Duration.ZERO);
    }

    @Test
    void shouldCountZeroForEverySeverityCauseHourAndWeekdayWhenEmpty() {
        IncidenceMetrics metrics = IncidenceMetrics.empty();

        assertThat(metrics.countBySeverity()).isEqualTo(zeroedBy(Severity.values()));
        assertThat(metrics.countByCause()).isEqualTo(zeroedBy(Cause.values()));
        assertThat(metrics.countByStartHour()).isEqualTo(zeroes(HOURS_PER_DAY));
        assertThat(metrics.countByWeekday()).isEqualTo(zeroes(DAYS_PER_WEEK));
    }

    @Test
    void shouldBeEqualToMetricsWithAllValuesAtZeroWhenEmpty() {
        assertThat(IncidenceMetrics.empty()).isEqualTo(zeroMetrics()).hasSameHashCodeAs(zeroMetrics());
    }

    private static IncidenceMetrics zeroMetrics() {
        return anIncidenceMetrics().withIncidenceCount(0)
                .withCountBySeverity(zeroedBy(Severity.values()))
                .withCountByCause(zeroedBy(Cause.values()))
                .withCountByStartHour(zeroes(HOURS_PER_DAY))
                .withCountByWeekday(zeroes(DAYS_PER_WEEK))
                .withLastingIncidenceCount(0)
                .withLongestIncidence(Duration.ZERO).withAffectedTime(Duration.ZERO)
                .withTotalDuration(Duration.ZERO).build();
    }

    private static <T> Executable keepsItsCopy(T source, T expected, Function<T, IncidenceMetricsTestBuilder> withSource,
                                               Consumer<T> modification, Function<IncidenceMetrics, T> read) {
        return () -> {
            IncidenceMetrics metrics = withSource.apply(source).build();

            modification.accept(source);

            assertThat(read.apply(metrics)).isEqualTo(expected);
        };
    }

    private static <K, V> Map<K, V> replacing(Map<K, V> map, K key, V value) {
        map.put(key, value);
        return map;
    }

    private static List<Integer> replacing(List<Integer> list, int index, Integer value) {
        list.set(index, value);
        return list;
    }

    private static List<Integer> zeroes(int size) {
        return new ArrayList<>(Collections.nCopies(size, 0));
    }

    private static <K> Map<K, Integer> zeroedBy(K[] keys) {
        Map<K, Integer> counts = new HashMap<>();
        for (K key : keys) {
            counts.put(key, 0);
        }
        return counts;
    }
}
