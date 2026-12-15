package es.codeurjc.students.trainfyre.ingest.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LineNameTest {

    private static final String SHORT_NAME = "27";
    private static final String LONG_NAME = "Glorieta de Embajadores - Plaza de Castilla";

    @Test
    void shouldKeepBothNamesWhenBothAreGiven() {
        LineName name = new LineName(SHORT_NAME, LONG_NAME);

        assertThat(name.shortName()).isEqualTo(SHORT_NAME);
        assertThat(name.longName()).isEqualTo(LONG_NAME);
    }

    @Test
    void shouldStripBothNames() {
        LineName name = new LineName("  " + SHORT_NAME + " ", "\t" + LONG_NAME + "\n");

        assertThat(name).isEqualTo(new LineName(SHORT_NAME, LONG_NAME));
    }

    @ParameterizedTest(name = "[{index}] short=''{0}'' long=''{1}''")
    @MethodSource("onlyOneNameGiven")
    void shouldCopyTheNameGivenToTheOneThatIsMissing(String shortName, String longName, String expected) {
        LineName name = new LineName(shortName, longName);

        assertThat(name.shortName()).isEqualTo(expected);
        assertThat(name.longName()).isEqualTo(expected);
    }

    @ParameterizedTest(name = "[{index}] short=''{0}'' long=''{1}''")
    @MethodSource("noNameGiven")
    void shouldRejectWhenNeitherNameIsGiven(String shortName, String longName) {
        assertThatThrownBy(() -> new LineName(shortName, longName)).isInstanceOf(IllegalArgumentException.class);
    }

    private static Stream<Arguments> onlyOneNameGiven() {
        return Stream.of(
                Arguments.of(SHORT_NAME, null, SHORT_NAME),
                Arguments.of(SHORT_NAME, "", SHORT_NAME),
                Arguments.of(SHORT_NAME, "  ", SHORT_NAME),
                Arguments.of(null, LONG_NAME, LONG_NAME),
                Arguments.of("", LONG_NAME, LONG_NAME),
                Arguments.of(" ", LONG_NAME, LONG_NAME));
    }

    private static Stream<Arguments> noNameGiven() {
        return Stream.of(
                Arguments.of(null, null),
                Arguments.of("", ""),
                Arguments.of(" ", "\t"),
                Arguments.of(null, " "));
    }
}
