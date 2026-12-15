package es.codeurjc.students.trainfyre.statistics.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.LocalDate;
import java.util.UUID;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.statistics.IncidenceMetricsTestBuilder.anIncidenceMetrics;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StatisticTest {

    private static final StatisticTarget TARGET = new MapTarget(UUID.fromString("00000000-0000-0000-0000-000000000001"));
    private static final StatisticKey KEY = new StatisticKey(TARGET, Granularity.DAY, LocalDate.of(2026, 3, 18));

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

    @Test
    void shouldKeepTheKeyAndTheMetrics() {
        IncidenceMetrics metrics = anIncidenceMetrics().build();

        Statistic statistic = new Statistic(KEY, metrics);

        assertThat(statistic.key()).isEqualTo(KEY);
        assertThat(statistic.metrics()).isEqualTo(metrics);
    }
}
