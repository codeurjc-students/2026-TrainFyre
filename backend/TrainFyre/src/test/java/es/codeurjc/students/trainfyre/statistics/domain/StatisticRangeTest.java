package es.codeurjc.students.trainfyre.statistics.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.LocalDate;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StatisticRangeTest {

    private static final LocalDate FIRST = LocalDate.of(2026, 12, 16);
    private static final LocalDate LAST = LocalDate.of(2026, 12, 25);

    @Test
    void shouldKeepTheFirstAndTheLastDay() {
        StatisticRange range = new StatisticRange(FIRST, LAST);

        assertThat(range.firstDay()).isEqualTo(FIRST);
        assertThat(range.lastDay()).isEqualTo(LAST);
    }

    @Test
    void shouldAcceptASingleDay() {
        StatisticRange range = new StatisticRange(FIRST, FIRST);

        assertThat(range.firstDay()).isEqualTo(range.lastDay());
    }

    @Test
    void shouldThrowIllegalArgumentExceptionWhenTheFirstDayIsAfterTheLastOne() {
        assertThatThrownBy(() -> new StatisticRange(LAST, FIRST)).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("nullDays")
    void shouldThrowNullPointerExceptionWhenADayIsNull(String name, Executable creation) {
        assertThatThrownBy(creation::execute).isInstanceOf(NullPointerException.class);
    }

    static Stream<Arguments> nullDays() {
        return Stream.of(
                Arguments.of("null first day", (Executable) () -> new StatisticRange(null, LAST)),
                Arguments.of("null last day", (Executable) () -> new StatisticRange(FIRST, null)));
    }
}
