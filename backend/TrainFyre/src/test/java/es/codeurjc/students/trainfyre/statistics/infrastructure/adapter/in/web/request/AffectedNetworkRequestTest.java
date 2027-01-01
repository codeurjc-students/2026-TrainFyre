package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.statistics.domain.AffectedNetwork;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.common.RequestValidation.violatedPaths;
import static es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.request.IncidenceConstraints.TEXT_MAX_LENGTH;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AffectedNetworkRequestTest {

    private static final String PROVIDER = "renfe";
    private static final String MAP = "cercanias-madrid";
    private static final List<String> LINES = List.of("C1", "C2");

    @Test
    void shouldAcceptRequestWithAllTheData() {
        assertThat(violatedPaths(new AffectedNetworkRequest(PROVIDER, MAP, LINES))).isEmpty();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("requestsWithInvalidData")
    void shouldRejectMissingBlankOrTooLongData(String scenario, AffectedNetworkRequest request, String expectedPath) {
        assertThat(violatedPaths(request)).contains(expectedPath);
    }

    @Test
    void shouldBuildTheNetworkWithTheSameData() {
        assertThat(new AffectedNetworkRequest(PROVIDER, MAP, LINES).toDomain())
                .isEqualTo(new AffectedNetwork(new DataSource(PROVIDER, MAP), LINES));
    }

    @Test
    void shouldThrowIllegalArgumentExceptionWhenTheDomainRejectsTheData() {
        AffectedNetworkRequest duplicated = new AffectedNetworkRequest(PROVIDER, MAP, List.of("C1", "C1"));

        assertThatThrownBy(duplicated::toDomain).isInstanceOf(IllegalArgumentException.class);
    }

    private static Stream<Arguments> requestsWithInvalidData() {
        String tooLong = "x".repeat(TEXT_MAX_LENGTH + 1);
        List<String> withNull = new ArrayList<>(Arrays.asList("C1", null));

        return Stream.of(
                Arguments.of("null provider", new AffectedNetworkRequest(null, MAP, LINES), "provider"),
                Arguments.of("blank provider", new AffectedNetworkRequest(" ", MAP, LINES), "provider"),
                Arguments.of("too long provider", new AffectedNetworkRequest(tooLong, MAP, LINES), "provider"),
                Arguments.of("null map", new AffectedNetworkRequest(PROVIDER, null, LINES), "mapExternalId"),
                Arguments.of("blank map", new AffectedNetworkRequest(PROVIDER, "", LINES), "mapExternalId"),
                Arguments.of("too long map", new AffectedNetworkRequest(PROVIDER, tooLong, LINES), "mapExternalId"),
                Arguments.of("null lines", new AffectedNetworkRequest(PROVIDER, MAP, null), "lineExternalIds"),
                Arguments.of("empty lines", new AffectedNetworkRequest(PROVIDER, MAP, List.of()), "lineExternalIds"),
                Arguments.of("null line", new AffectedNetworkRequest(PROVIDER, MAP, withNull), "lineExternalIds[1].<list element>"),
                Arguments.of("blank line", new AffectedNetworkRequest(PROVIDER, MAP, List.of("C1", " ")),
                        "lineExternalIds[1].<list element>"),
                Arguments.of("too long line", new AffectedNetworkRequest(PROVIDER, MAP, List.of(tooLong)),
                        "lineExternalIds[0].<list element>")
        );
    }
}
