package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.common.PagedResponse;
import es.codeurjc.students.trainfyre.statistics.domain.Cause;
import es.codeurjc.students.trainfyre.statistics.domain.Incidence;
import es.codeurjc.students.trainfyre.statistics.domain.Severity;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

import static es.codeurjc.students.trainfyre.statistics.IncidenceTestBuilder.anIncidence;
import static org.assertj.core.api.Assertions.assertThat;

class IncidenceResponseTest {

    private static final ZonedDateTime TIMESTAMP = ZonedDateTime.parse("2026-01-01T10:00:00Z");

    @Test
    void shouldExposeTheIdAndEveryGroupWithPlainValues() {
        Incidence incidence = anIncidence().withExternalId("ext-1").build();

        IncidenceResponse response = IncidenceResponse.from(incidence);

        assertThat(response).isEqualTo(new IncidenceResponse(
                incidence.getId(),
                new AffectedNetworkResponse("renfe", "map-1", List.of("line-1", "line-2", "line-3")),
                new OccurrenceResponse(TIMESTAMP, Duration.ofMinutes(30), false),
                new DescriptionResponse("Train failure", "The train's engine has broken down and won't start."),
                new ClassificationResponse(Severity.MODERATE, Cause.MEDICAL_EMERGENCY),
                "ext-1"));
    }

    @Test
    void shouldExposeTheGivenIdWithTheDetails() {
        Incidence incidence = anIncidence().build();
        UUID id = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");

        assertThat(IncidenceResponse.from(id, incidence.getIncidenceDetails()))
                .isEqualTo(new IncidenceResponse(id, AffectedNetworkResponse.from(incidence.getAffectedNetwork()),
                        OccurrenceResponse.from(incidence.getOccurrence()),
                        DescriptionResponse.from(incidence.getDescription()),
                        ClassificationResponse.from(incidence.getClassification()), null));
    }

    @Test
    void shouldKeepThePageDataAndConvertTheIncidencesOfAPage() {
        Incidence first = anIncidence().build();
        Incidence second = anIncidence().build();

        PagedResponse<IncidenceResponse> page = IncidenceResponse.fromPage(
                new PagedResponse<>(List.of(first, second), 3, 2, 8));

        assertThat(page.content()).containsExactly(IncidenceResponse.from(first), IncidenceResponse.from(second));
        assertThat(page.page()).isEqualTo(3);
        assertThat(page.size()).isEqualTo(2);
        assertThat(page.totalElements()).isEqualTo(8);
    }
}
