package es.codeurjc.students.trainfyre.statistics.application;

import es.codeurjc.students.trainfyre.statistics.application.port.in.command.GenerateDayStatisticsCommand;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.LocalDate;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GenerateDayStatisticsCommandTest {

    private static final UUID MAP_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final LocalDate DAY = LocalDate.of(2026, 3, 18);

    @ParameterizedTest(name = "{0}")
    @MethodSource("nullArguments")
    void shouldThrowNullPointerExceptionWhenAnArgumentIsNull(String name, Executable creation) {
        assertThatThrownBy(creation::execute).isInstanceOf(NullPointerException.class);
    }

    static Stream<Arguments> nullArguments() {
        return Stream.of(
                Arguments.of("null map id", (Executable) () -> new GenerateDayStatisticsCommand(null, DAY)),
                Arguments.of("null day", (Executable) () -> new GenerateDayStatisticsCommand(MAP_ID, null)));
    }

    @Test
    void shouldKeepTheMapIdAndTheDay() {
        GenerateDayStatisticsCommand command = new GenerateDayStatisticsCommand(MAP_ID, DAY);

        assertThat(command.mapId()).isEqualTo(MAP_ID);
        assertThat(command.day()).isEqualTo(DAY);
    }
}
