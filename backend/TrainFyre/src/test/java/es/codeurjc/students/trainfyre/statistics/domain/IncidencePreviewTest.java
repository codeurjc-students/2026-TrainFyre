package es.codeurjc.students.trainfyre.statistics.domain;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.function.Executable;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class IncidencePreviewTest {

    private static final List<String> LINES = List.of("27");
    private static final Description DESCRIPTION = new Description("Obras", "Desvío por obras.");

    @ParameterizedTest
    @MethodSource("missingValues")
    void shouldRequireTheLinesTheDescriptionAndTheSeverity(Executable creation) {
        assertThatThrownBy(creation::execute).isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest(name = "«{0}» is titled «{1}»")
    @CsvSource({
            "Obras: Marianistas. Afectadas 3 líneas de EMT., Obras: Marianistas",
            "Obras: Calle Ciclón. Afectada línea 105 de EMT., Obras: Calle Ciclón",
            "Huelga. Afectadas todas las líneas de EMT., Huelga",
            "Gran Vía. Afectadas 12 líneas de EMT, Gran Vía",
            "CORTE EN SOL. AFECTADAS 3 LÍNEAS DE EMT., CORTE EN SOL",
            "Sol. Afectadas 3 li\u0301neas de EMT., Sol"})
    void shouldLeaveOutOfTheTitleTheLinesThatTheProviderCountsAtTheEnd(String name, String title) {
        assertThat(titleOf(name)).isEqualTo(title);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "Manifestación en Sol",
            "Afectadas 3 líneas de EMT.",
            "Afectadas 3 líneas de EMT. Desvío por obras",
            "Zona afectada por obras"})
    void shouldKeepTheTitleWhenItSaysSomethingElse(String name) {
        assertThat(titleOf(name)).isEqualTo(name);
    }

    private static String titleOf(String name) {
        return new IncidencePreview(LINES, new Description(name, "Resumen"), Severity.LOW).title();
    }

    static Stream<Executable> missingValues() {
        return Stream.of(
                () -> new IncidencePreview(null, DESCRIPTION, Severity.LOW),
                () -> new IncidencePreview(LINES, null, Severity.LOW),
                () -> new IncidencePreview(LINES, DESCRIPTION, null));
    }
}
