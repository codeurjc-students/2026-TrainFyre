package es.codeurjc.students.trainfyre.trips.domain;

import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.LocalDate;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LineDayTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 28);

    static Stream<Executable> nullValues() {
        return Stream.of(
                () -> new LineDay(null, "10", "C5", DAY),
                () -> new LineDay("renfe", null, "C5", DAY),
                () -> new LineDay("renfe", "10", null, DAY),
                () -> new LineDay("renfe", "10", "C5", null));
    }

    @ParameterizedTest(name = "null value {index}")
    @MethodSource("nullValues")
    void shouldRejectNullValues(Executable creation) {
        assertThatThrownBy(creation::execute).isInstanceOf(NullPointerException.class);
    }

    static Stream<Executable> blankValues() {
        return Stream.of(
                () -> new LineDay(" ", "10", "C5", DAY),
                () -> new LineDay("renfe", " ", "C5", DAY),
                () -> new LineDay("renfe", "10", " ", DAY));
    }

    @ParameterizedTest(name = "blank value {index}")
    @MethodSource("blankValues")
    void shouldRejectBlankIds(Executable creation) {
        assertThatThrownBy(creation::execute).isInstanceOf(IllegalArgumentException.class);
    }
}
