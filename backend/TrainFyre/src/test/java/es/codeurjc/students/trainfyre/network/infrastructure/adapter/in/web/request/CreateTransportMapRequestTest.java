package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.network.application.port.in.command.CreateTransportMapCommand;
import es.codeurjc.students.trainfyre.network.domain.Line;
import es.codeurjc.students.trainfyre.network.domain.LineType;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;

import static es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.request.RequestValidation.violatedPaths;
import static org.assertj.core.api.Assertions.assertThat;

class CreateTransportMapRequestTest {

    private static final MapMetadataRequest METADATA =
            new MapMetadataRequest("renfe", "cercanias-madrid", "Cercanías Madrid", "Europe/Madrid", "ES", null);
    private static final LineNameRequest LINE_NAME = new LineNameRequest("C1", "Cercanías C1");
    private static final LineRequest FIRST_LINE = new LineRequest("C1", LINE_NAME, LineType.RAIL, null);
    private static final LineRequest SECOND_LINE = new LineRequest("C2", LINE_NAME, LineType.RAIL, null);
    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");

    @Test
    void shouldAcceptRequestWithMetadataAndLines() {
        assertThat(violatedPaths(new CreateTransportMapRequest(METADATA, List.of(FIRST_LINE, SECOND_LINE)))).isEmpty();
    }

    @Test
    void shouldAcceptRequestWithoutLines() {
        assertThat(violatedPaths(new CreateTransportMapRequest(METADATA, null))).isEmpty();
    }

    @Test
    void shouldRejectRequestWithoutMetadata() {
        assertThat(violatedPaths(new CreateTransportMapRequest(null, List.of(FIRST_LINE)))).containsExactly("metadata");
    }

    @Test
    void shouldValidateTheNestedMetadataAndEachLine() {
        MapMetadataRequest invalidMetadata =
                new MapMetadataRequest("renfe", "cercanias-madrid", " ", "Europe/Madrid", null, null);
        LineRequest invalidLine = new LineRequest(" ", LINE_NAME, LineType.RAIL, null);

        assertThat(violatedPaths(new CreateTransportMapRequest(invalidMetadata, List.of(FIRST_LINE, invalidLine))))
                .containsExactlyInAnyOrder("metadata.name", "lines[1].externalId");
    }

    @Test
    void shouldRejectNullLine() {
        assertThat(violatedPaths(new CreateTransportMapRequest(METADATA, Arrays.asList(FIRST_LINE, null))))
                .containsExactly("lines[1].<list element>");
    }

    @Test
    void shouldBuildCommandWithTheMetadataTheLinesAndTheInstant() {
        CreateTransportMapCommand command =
                new CreateTransportMapRequest(METADATA, List.of(FIRST_LINE, SECOND_LINE)).toCommand(NOW);

        assertThat(command.mapMetadata()).isEqualTo(METADATA.toDomain());
        assertThat(command.lines()).extracting(Line::getExternalId).containsExactlyInAnyOrder("C1", "C2");
        assertThat(command.lines()).allSatisfy(line -> assertThat(line.getId()).isNull());
        assertThat(command.now()).isEqualTo(NOW);
    }

    @Test
    void shouldBuildCommandWithoutLinesWhenLinesAreMissing() {
        CreateTransportMapCommand command = new CreateTransportMapRequest(METADATA, null).toCommand(NOW);

        assertThat(command.lines()).isEmpty();
    }
}
