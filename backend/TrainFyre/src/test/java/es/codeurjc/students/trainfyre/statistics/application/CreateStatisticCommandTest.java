package es.codeurjc.students.trainfyre.statistics.application;

import es.codeurjc.students.trainfyre.statistics.application.port.in.command.CreateStatisticCommand;
import es.codeurjc.students.trainfyre.statistics.domain.Granularity;
import es.codeurjc.students.trainfyre.statistics.domain.IncidenceMetrics;
import es.codeurjc.students.trainfyre.statistics.domain.MapTarget;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;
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

class CreateStatisticCommandTest {

    private static final StatisticKey KEY = new StatisticKey(
            new MapTarget(UUID.fromString("00000000-0000-0000-0000-000000000001")),
            Granularity.DAY,
            LocalDate.of(2026, 3, 18));

    @ParameterizedTest(name = "{0}")
    @MethodSource("nullArguments")
    void shouldThrowNullPointerExceptionWhenAnArgumentIsNull(String name, StatisticKey key, IncidenceMetrics metrics) {
        assertThatThrownBy(() -> new CreateStatisticCommand(key, metrics)).isInstanceOf(NullPointerException.class);
    }

    static Stream<Arguments> nullArguments() {
        return Stream.of(
                Arguments.of("null key", null, anIncidenceMetrics().build()),
                Arguments.of("null metrics", KEY, null));
    }

    @Test
    void shouldKeepTheKeyAndTheMetrics() {
        IncidenceMetrics metrics = anIncidenceMetrics().build();

        CreateStatisticCommand command = new CreateStatisticCommand(KEY, metrics);

        assertThat(command.key()).isEqualTo(KEY);
        assertThat(command.metrics()).isEqualTo(metrics);
    }
}
