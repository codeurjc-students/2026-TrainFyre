package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.statistics.application.port.in.command.CreateIncidenceCommand;
import es.codeurjc.students.trainfyre.statistics.domain.Cause;
import es.codeurjc.students.trainfyre.statistics.domain.Severity;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Set;

import static es.codeurjc.students.trainfyre.common.RequestValidation.violatedPaths;
import static org.assertj.core.api.Assertions.assertThat;

class CreateIncidenceRequestTest {

    private static final AffectedNetworkRequest NETWORK = new AffectedNetworkRequest("renfe", "map-1", List.of("C1"));
    private static final OccurrenceRequest OCCURRENCE = new OccurrenceRequest(
            ZonedDateTime.parse("2026-09-30T10:00:00Z"), Duration.ofMinutes(5));
    private static final DescriptionRequest DESCRIPTION = new DescriptionRequest("Avería", "Interrupción");
    private static final ClassificationRequest CLASSIFICATION = new ClassificationRequest(Severity.MODERATE,
            Cause.WEATHER);

    @Test
    void shouldAcceptRequestWithAllTheGroups() {
        assertThat(violatedPaths(new CreateIncidenceRequest(NETWORK, OCCURRENCE, DESCRIPTION, CLASSIFICATION, null)))
                .isEmpty();
    }

    @Test
    void shouldRejectAnExternalIdLongerThanTheColumn() {
        CreateIncidenceRequest request = new CreateIncidenceRequest(NETWORK, OCCURRENCE, DESCRIPTION, CLASSIFICATION,
                "x".repeat(256));

        assertThat(violatedPaths(request)).isEqualTo(Set.of("externalId"));
    }

    @Test
    void shouldRejectMissingGroups() {
        assertThat(violatedPaths(new CreateIncidenceRequest(null, null, null, null, null)))
                .isEqualTo(Set.of("affectedNetwork", "occurrence", "description", "classification"));
    }

    @Test
    void shouldValidateTheDataInsideEveryGroup() {
        CreateIncidenceRequest request = new CreateIncidenceRequest(
                new AffectedNetworkRequest(" ", "map-1", List.of("C1")),
                new OccurrenceRequest(null, null),
                new DescriptionRequest(" ", "Interrupción"),
                new ClassificationRequest(null, Cause.WEATHER),
                null);

        assertThat(violatedPaths(request)).isEqualTo(Set.of("affectedNetwork.provider", "occurrence.timestamp",
                "description.name", "classification.severity"));
    }

    @Test
    void shouldBuildTheCommandWithTheDomainGroups() {
        CreateIncidenceCommand command = new CreateIncidenceRequest(NETWORK, OCCURRENCE, DESCRIPTION, CLASSIFICATION,
                "ext-1").toCommand();

        assertThat(command).isEqualTo(new CreateIncidenceCommand(NETWORK.toDomain(), OCCURRENCE.toDomain(),
                DESCRIPTION.toDomain(), CLASSIFICATION.toDomain(), "ext-1"));
    }
}
