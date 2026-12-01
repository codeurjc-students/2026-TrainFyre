package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.statistics.domain.Occurrence;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.ZonedDateTime;

import static es.codeurjc.students.trainfyre.common.RequestValidation.violatedPaths;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OccurrenceRequestTest {

    private static final ZonedDateTime TIMESTAMP = ZonedDateTime.parse("2026-09-30T10:00:00Z");

    @Test
    void shouldAcceptRequestWithTimestampAndWithOrWithoutDuration() {
        assertThat(violatedPaths(new OccurrenceRequest(TIMESTAMP, Duration.ofMinutes(5)))).isEmpty();
        assertThat(violatedPaths(new OccurrenceRequest(TIMESTAMP, null))).isEmpty();
    }

    @Test
    void shouldRejectMissingTimestamp() {
        assertThat(violatedPaths(new OccurrenceRequest(null, Duration.ZERO))).containsExactly("timestamp");
    }

    @Test
    void shouldBuildTheOccurrenceWithTheSameData() {
        assertThat(new OccurrenceRequest(TIMESTAMP, Duration.ofMinutes(5)).toDomain())
                .isEqualTo(new Occurrence(TIMESTAMP, Duration.ofMinutes(5)));
    }

    @Test
    void shouldBuildAnInstantaneousOccurrenceWhenThereIsNoDuration() {
        assertThat(new OccurrenceRequest(TIMESTAMP, null).toDomain().isInstantaneous()).isTrue();
    }

    @Test
    void shouldThrowIllegalArgumentExceptionWhenTheDurationIsNegative() {
        OccurrenceRequest request = new OccurrenceRequest(TIMESTAMP, Duration.ofMinutes(-1));

        assertThatThrownBy(request::toDomain).isInstanceOf(IllegalArgumentException.class);
    }
}
