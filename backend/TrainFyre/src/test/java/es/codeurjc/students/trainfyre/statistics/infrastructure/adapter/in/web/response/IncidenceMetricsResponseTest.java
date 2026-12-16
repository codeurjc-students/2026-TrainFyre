package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.statistics.domain.IncidenceMetrics;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static es.codeurjc.students.trainfyre.statistics.IncidenceMetricsTestBuilder.anIncidenceMetrics;
import static org.assertj.core.api.Assertions.assertThat;

class IncidenceMetricsResponseTest {

    @Test
    void shouldExposeEveryMetricWithPlainValues() {
        IncidenceMetrics metrics = anIncidenceMetrics().build();

        IncidenceMetricsResponse response = IncidenceMetricsResponse.from(metrics);

        assertThat(response).isEqualTo(new IncidenceMetricsResponse(
                metrics.incidenceCount(),
                metrics.countBySeverity(),
                metrics.countByCause(),
                metrics.countByStartHour(),
                metrics.countByWeekday(),
                metrics.lastingIncidenceCount(),
                Duration.ofMinutes(120),
                Duration.ofMinutes(60),
                Duration.ofMinutes(90)));
    }
}
