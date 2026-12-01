package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.statistics.application.port.in.command.UpdateIncidenceCommand;
import es.codeurjc.students.trainfyre.statistics.domain.Cause;
import es.codeurjc.students.trainfyre.statistics.domain.Severity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Duration;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.common.RequestValidation.violatedPaths;
import static org.assertj.core.api.Assertions.assertThat;

class UpdateIncidenceRequestTest {

    private static final UUID ID = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
    private static final AffectedNetworkRequest NETWORK = new AffectedNetworkRequest("renfe", "map-1", List.of("C1"));
    private static final OccurrenceRequest OCCURRENCE = new OccurrenceRequest(
            ZonedDateTime.parse("2026-09-30T10:00:00Z"), Duration.ofMinutes(5));
    private static final DescriptionRequest DESCRIPTION = new DescriptionRequest("Avería", "Interrupción");
    private static final ClassificationRequest CLASSIFICATION = new ClassificationRequest(Severity.MODERATE,
            Cause.WEATHER);

    @ParameterizedTest(name = "{0}")
    @MethodSource("requestsWithAtLeastOneGroup")
    void shouldAcceptRequestWithAtLeastOneGroup(String scenario, UpdateIncidenceRequest request) {
        assertThat(violatedPaths(request)).isEmpty();
    }

    @Test
    void shouldRejectRequestWithoutAnyGroup() {
        assertThat(violatedPaths(new UpdateIncidenceRequest(null, null, null, null))).containsExactly("modifying");
    }

    @Test
    void shouldValidateTheDataInsideTheGroupsThatArePresent() {
        UpdateIncidenceRequest request = new UpdateIncidenceRequest(
                new AffectedNetworkRequest(" ", "map-1", List.of("C1")),
                new OccurrenceRequest(null, null),
                new DescriptionRequest(" ", "Interrupción"),
                new ClassificationRequest(null, Cause.WEATHER));

        assertThat(violatedPaths(request)).isEqualTo(Set.of("affectedNetwork.provider", "occurrence.timestamp",
                "description.name", "classification.severity"));
    }

    @Test
    void shouldBuildTheCommandWithAllTheGroups() {
        UpdateIncidenceCommand command = new UpdateIncidenceRequest(NETWORK, OCCURRENCE, DESCRIPTION, CLASSIFICATION)
                .toCommand(ID);

        assertThat(command).isEqualTo(new UpdateIncidenceCommand(ID, NETWORK.toDomain(), OCCURRENCE.toDomain(),
                DESCRIPTION.toDomain(), CLASSIFICATION.toDomain()));
    }

    @Test
    void shouldKeepAbsentGroupsAsNullInTheCommand() {
        UpdateIncidenceCommand command = new UpdateIncidenceRequest(null, null, DESCRIPTION, null).toCommand(ID);

        assertThat(command).isEqualTo(new UpdateIncidenceCommand(ID, null, null, DESCRIPTION.toDomain(), null));
    }

    private static Stream<Arguments> requestsWithAtLeastOneGroup() {
        return Stream.of(
                Arguments.of("only affected network", new UpdateIncidenceRequest(NETWORK, null, null, null)),
                Arguments.of("only occurrence", new UpdateIncidenceRequest(null, OCCURRENCE, null, null)),
                Arguments.of("only description", new UpdateIncidenceRequest(null, null, DESCRIPTION, null)),
                Arguments.of("only classification", new UpdateIncidenceRequest(null, null, null, CLASSIFICATION)),
                Arguments.of("all groups", new UpdateIncidenceRequest(NETWORK, OCCURRENCE, DESCRIPTION, CLASSIFICATION))
        );
    }
}
