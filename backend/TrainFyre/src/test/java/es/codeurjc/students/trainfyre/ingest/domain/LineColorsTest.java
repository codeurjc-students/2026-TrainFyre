package es.codeurjc.students.trainfyre.ingest.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LineColorsTest {

    private static final String COLOR = "0178BC";
    private static final String TEXT_COLOR = "FFFFFF";

    @Test
    void shouldKeepTheColorAndTheTextColorWhenTheyAreValid() {
        LineColors colors = new LineColors(COLOR, TEXT_COLOR);

        assertThat(colors.color()).isEqualTo(COLOR);
        assertThat(colors.textColor()).isEqualTo(TEXT_COLOR);
    }

    @ParameterizedTest(name = "[{index}] {0} -> {1}")
    @MethodSource("colorsWrittenInAnotherWay")
    void shouldNormalizeColorsToUppercaseWithoutHashAndStripped(String written, String normalized) {
        LineColors colors = new LineColors(written, written);

        assertThat(colors.color()).isEqualTo(normalized);
        assertThat(colors.textColor()).isEqualTo(normalized);
    }

    @Test
    void shouldBeEqualWhenTheColorsAreTheSameWrittenInAnotherWay() {
        assertThat(new LineColors("#0178bc", " ffffff ")).isEqualTo(new LineColors(COLOR, TEXT_COLOR));
    }

    @Test
    void shouldRejectNullColor() {
        assertThatThrownBy(() -> new LineColors(null, TEXT_COLOR)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldRejectNullTextColor() {
        assertThatThrownBy(() -> new LineColors(COLOR, null)).isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest(name = "[{index}] ''{0}''")
    @ValueSource(strings = {"", " ", "FFF", "FFFFFFF", "GGGGGG", "##FFFFF", "red"})
    void shouldRejectColorsThatAreNotSixHexadecimalDigits(String invalid) {
        assertThatThrownBy(() -> new LineColors(invalid, TEXT_COLOR)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new LineColors(COLOR, invalid)).isInstanceOf(IllegalArgumentException.class);
    }

    private static Stream<Arguments> colorsWrittenInAnotherWay() {
        return Stream.of(
                Arguments.of("#0178bc", "0178BC"),
                Arguments.of("0178bc", "0178BC"),
                Arguments.of("  #ffffff  ", "FFFFFF"));
    }
}
