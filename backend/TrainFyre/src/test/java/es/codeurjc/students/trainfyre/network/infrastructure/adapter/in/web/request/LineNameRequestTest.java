package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.network.domain.LineName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.request.NetworkConstraints.NAME_MAX_LENGTH;
import static es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.request.RequestValidation.violatedPaths;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LineNameRequestTest {

    private static final String SHORT_NAME = "C1";
    private static final String LONG_NAME = "Cercanías Madrid C1";

    @Test
    void shouldBuildNameWithBothNamesWhenBothAreGiven() {
        LineName name = new LineNameRequest(SHORT_NAME, LONG_NAME).toDomain();

        assertThat(name).isEqualTo(new LineName(SHORT_NAME, LONG_NAME));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("onlyOneName")
    void shouldBuildNameReusingTheOnlyNameWhenOneIsMissing(String scenario, String shortName, String longName) {
        LineName name = new LineNameRequest(shortName, longName).toDomain();

        assertThat(name).isEqualTo(new LineName(SHORT_NAME, SHORT_NAME));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("noName")
    void shouldThrowIllegalArgumentExceptionWhenNoNameIsGiven(String scenario, String shortName, String longName) {
        LineNameRequest request = new LineNameRequest(shortName, longName);

        assertThatThrownBy(request::toDomain).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldAcceptNamesWithTheMaximumLength() {
        String name = "a".repeat(NAME_MAX_LENGTH);

        assertThat(violatedPaths(new LineNameRequest(name, name))).isEmpty();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("tooLongNames")
    void shouldRejectNamesLongerThanTheColumn(String scenario, String shortName, String longName, String path) {
        assertThat(violatedPaths(new LineNameRequest(shortName, longName))).containsExactly(path);
    }

    private static Stream<Arguments> onlyOneName() {
        return Stream.of(
                Arguments.of("null long name", SHORT_NAME, null),
                Arguments.of("blank long name", SHORT_NAME, "  "),
                Arguments.of("null short name", null, SHORT_NAME),
                Arguments.of("blank short name", "", SHORT_NAME)
        );
    }

    private static Stream<Arguments> noName() {
        return Stream.of(
                Arguments.of("both null", null, null),
                Arguments.of("both blank", " ", ""),
                Arguments.of("null and blank", null, "  ")
        );
    }

    private static Stream<Arguments> tooLongNames() {
        String tooLong = "a".repeat(NAME_MAX_LENGTH + 1);
        return Stream.of(
                Arguments.of("short name", tooLong, LONG_NAME, "shortName"),
                Arguments.of("long name", SHORT_NAME, tooLong, "longName")
        );
    }
}
