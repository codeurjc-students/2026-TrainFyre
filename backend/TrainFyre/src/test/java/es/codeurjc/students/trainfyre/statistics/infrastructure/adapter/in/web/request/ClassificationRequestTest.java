package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.statistics.domain.Cause;
import es.codeurjc.students.trainfyre.statistics.domain.Classification;
import es.codeurjc.students.trainfyre.statistics.domain.Severity;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static es.codeurjc.students.trainfyre.common.RequestValidation.violatedPaths;
import static org.assertj.core.api.Assertions.assertThat;

class ClassificationRequestTest {

    @Test
    void shouldAcceptSeverityAndCause() {
        assertThat(violatedPaths(new ClassificationRequest(Severity.HIGH, Cause.STRIKE))).isEmpty();
    }

    @Test
    void shouldRejectMissingSeverityAndCause() {
        assertThat(violatedPaths(new ClassificationRequest(null, null))).isEqualTo(Set.of("severity", "cause"));
    }

    @Test
    void shouldBuildTheClassificationWithTheSameData() {
        assertThat(new ClassificationRequest(Severity.HIGH, Cause.STRIKE).toDomain())
                .isEqualTo(new Classification(Severity.HIGH, Cause.STRIKE));
    }
}
