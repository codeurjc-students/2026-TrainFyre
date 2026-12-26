package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.statistics.domain.Description;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Set;

import static es.codeurjc.students.trainfyre.common.RequestValidation.violatedPaths;
import static es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.request.IncidenceConstraints.SUMMARY_MAX_LENGTH;
import static es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.request.IncidenceConstraints.TEXT_MAX_LENGTH;
import static org.assertj.core.api.Assertions.assertThat;

class DescriptionRequestTest {

    private static final String NAME = "Avería";
    private static final String SUMMARY = "Interrupción del servicio";

    @Test
    void shouldAcceptNameAndSummaryWithinTheLimit() {
        assertThat(violatedPaths(new DescriptionRequest(NAME, SUMMARY))).isEmpty();
        assertThat(violatedPaths(new DescriptionRequest("n".repeat(TEXT_MAX_LENGTH), "s".repeat(SUMMARY_MAX_LENGTH))))
                .isEmpty();
    }

    @ParameterizedTest(name = "[{index}] blank name")
    @NullAndEmptySource
    @ValueSource(strings = {" "})
    void shouldRejectBlankName(String name) {
        assertThat(violatedPaths(new DescriptionRequest(name, SUMMARY))).containsExactly("name");
    }

    @ParameterizedTest(name = "[{index}] blank summary")
    @NullAndEmptySource
    @ValueSource(strings = {" "})
    void shouldRejectBlankSummary(String summary) {
        assertThat(violatedPaths(new DescriptionRequest(NAME, summary))).containsExactly("summary");
    }

    @Test
    void shouldRejectNameAndSummaryLongerThanTheLimit() {
        DescriptionRequest request = new DescriptionRequest("n".repeat(TEXT_MAX_LENGTH + 1),
                "s".repeat(SUMMARY_MAX_LENGTH + 1));

        assertThat(violatedPaths(request)).isEqualTo(Set.of("name", "summary"));
    }

    @Test
    void shouldBuildTheDescriptionWithTheSameData() {
        assertThat(new DescriptionRequest(NAME, SUMMARY).toDomain()).isEqualTo(new Description(NAME, SUMMARY));
    }
}
