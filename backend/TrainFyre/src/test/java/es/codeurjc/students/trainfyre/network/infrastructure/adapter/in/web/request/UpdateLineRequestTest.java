package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.network.application.port.in.command.UpdateLineCommand;
import es.codeurjc.students.trainfyre.network.application.port.in.ref.LineRef;
import es.codeurjc.students.trainfyre.network.application.port.in.ref.MapRef;
import es.codeurjc.students.trainfyre.network.domain.LineChanges;
import es.codeurjc.students.trainfyre.network.domain.LineType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Instant;
import java.util.UUID;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.request.RequestValidation.violatedPaths;
import static org.assertj.core.api.Assertions.assertThat;

class UpdateLineRequestTest {

    private static final LineNameRequest NAME = new LineNameRequest("C1", "Cercanías Madrid C1");
    private static final LineColorsRequest COLORS = new LineColorsRequest("FF0000", "000000");
    private static final MapRef MAP = new MapRef.ById(UUID.fromString("123e4567-e89b-12d3-a456-426614174000"));
    private static final LineRef LINE = new LineRef.ByExternalId("C1");
    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");

    @Test
    void shouldRejectRequestWithoutAnyChange() {
        assertThat(violatedPaths(new UpdateLineRequest(null, null, null))).containsExactly("modifying");
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("requestsWithAtLeastOneChange")
    void shouldAcceptRequestWithAtLeastOneChange(String scenario, UpdateLineRequest request) {
        assertThat(violatedPaths(request)).isEmpty();
    }

    @Test
    void shouldValidateNestedNameAndColors() {
        UpdateLineRequest request = new UpdateLineRequest(
                new LineNameRequest("a".repeat(256), null), null, new LineColorsRequest("red", "000000"));

        assertThat(violatedPaths(request)).containsExactlyInAnyOrder("name.shortName", "colors.color");
    }

    @Test
    void shouldBuildCommandWithAllTheChanges() {
        UpdateLineCommand command = new UpdateLineRequest(NAME, LineType.METRO, COLORS).toCommand(MAP, LINE, NOW);

        assertThat(command.map()).isEqualTo(MAP);
        assertThat(command.line()).isEqualTo(LINE);
        assertThat(command.changes()).isEqualTo(new LineChanges(NAME.toDomain(), LineType.METRO, COLORS.toDomain()));
        assertThat(command.now()).isEqualTo(NOW);
    }

    @Test
    void shouldBuildCommandOnlyWithTheChangesThatAreGiven() {
        UpdateLineCommand command = new UpdateLineRequest(null, LineType.BUS, null).toCommand(MAP, LINE, NOW);

        assertThat(command.changes()).isEqualTo(new LineChanges(null, LineType.BUS, null));
    }

    private static Stream<Arguments> requestsWithAtLeastOneChange() {
        return Stream.of(
                Arguments.of("only name", new UpdateLineRequest(NAME, null, null)),
                Arguments.of("only type", new UpdateLineRequest(null, LineType.TRAM, null)),
                Arguments.of("only colors", new UpdateLineRequest(null, null, COLORS)),
                Arguments.of("all changes", new UpdateLineRequest(NAME, LineType.TRAM, COLORS))
        );
    }
}
