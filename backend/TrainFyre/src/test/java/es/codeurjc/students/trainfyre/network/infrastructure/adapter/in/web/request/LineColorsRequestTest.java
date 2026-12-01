package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.network.domain.HexColor;
import es.codeurjc.students.trainfyre.network.domain.LineColors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.request.RequestValidation.violatedPaths;
import static org.assertj.core.api.Assertions.assertThat;

class LineColorsRequestTest {

    private static final String COLOR = "FF0000";
    private static final String TEXT_COLOR = "000000";

    @Test
    void shouldBuildColorsFromBothHexColors() {
        LineColors colors = new LineColorsRequest("#ff0000", TEXT_COLOR).toDomain();

        assertThat(colors).isEqualTo(new LineColors(new HexColor(COLOR), new HexColor(TEXT_COLOR)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"FF0000", "ff0000", "#FF0000", "#a1B2c3"})
    void shouldAcceptSixDigitHexColorsWithOrWithoutHash(String color) {
        assertThat(violatedPaths(new LineColorsRequest(color, color))).isEmpty();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "FFF", "FF00000", "GG0000", "##FF0000", "red"})
    void shouldRejectColorsThatAreNotSixDigitHex(String invalid) {
        assertThat(violatedPaths(new LineColorsRequest(invalid, TEXT_COLOR))).containsExactly("color");
        assertThat(violatedPaths(new LineColorsRequest(COLOR, invalid))).containsExactly("textColor");
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("bothInvalid")
    void shouldReportBothColorsWhenBothAreInvalid(String scenario, String color, String textColor) {
        assertThat(violatedPaths(new LineColorsRequest(color, textColor)))
                .containsExactlyInAnyOrder("color", "textColor");
    }

    private static Stream<Arguments> bothInvalid() {
        return Stream.of(
                Arguments.of("both null", null, null),
                Arguments.of("both malformed", "red", "blue")
        );
    }
}
