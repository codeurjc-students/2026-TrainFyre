package es.codeurjc.students.trainfyre.trips.domain;

import es.codeurjc.students.trainfyre.common.domain.LineSource;
import es.codeurjc.students.trainfyre.common.domain.DataSource;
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
                () -> new LineDay(null, DAY),
                () -> new LineDay(new LineSource(new DataSource("renfe", "10"), "C5"), null));
    }

    @ParameterizedTest(name = "null value {index}")
    @MethodSource("nullValues")
    void shouldRejectNullValues(Executable creation) {
        assertThatThrownBy(creation::execute).isInstanceOf(NullPointerException.class);
    }
}
