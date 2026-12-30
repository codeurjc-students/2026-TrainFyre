package es.codeurjc.students.trainfyre.statistics.domain;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.function.Executable;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class IncidencePreviewTest {

    private static final List<String> LINES = List.of("27");
    private static final Description DESCRIPTION = new Description("Obras", "Desvío por obras.");

    @ParameterizedTest
    @MethodSource("missingValues")
    void shouldRequireTheLinesTheDescriptionAndTheSeverity(Executable creation) {
        assertThatThrownBy(creation::execute).isInstanceOf(NullPointerException.class);
    }

    static Stream<Executable> missingValues() {
        return Stream.of(
                () -> new IncidencePreview(null, DESCRIPTION, Severity.LOW),
                () -> new IncidencePreview(LINES, null, Severity.LOW),
                () -> new IncidencePreview(LINES, DESCRIPTION, null));
    }
}
