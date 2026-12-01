package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.network.application.port.in.command.CreateLineCommand;
import es.codeurjc.students.trainfyre.network.application.port.in.ref.MapRef;
import es.codeurjc.students.trainfyre.network.domain.HexColor;
import es.codeurjc.students.trainfyre.network.domain.Line;
import es.codeurjc.students.trainfyre.network.domain.LineColors;
import es.codeurjc.students.trainfyre.network.domain.LineName;
import es.codeurjc.students.trainfyre.network.domain.LineType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.util.UUID;

import static es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.request.NetworkConstraints.IDENTIFIER_MAX_LENGTH;
import static es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.request.RequestValidation.violatedPaths;
import static org.assertj.core.api.Assertions.assertThat;

class LineRequestTest {

    private static final String EXTERNAL_ID = "C1";
    private static final LineNameRequest NAME = new LineNameRequest("C1", "Cercanías Madrid C1");
    private static final LineColorsRequest COLORS = new LineColorsRequest("FF0000", "000000");
    private static final MapRef MAP = new MapRef.ById(UUID.fromString("123e4567-e89b-12d3-a456-426614174000"));
    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");

    private static LineRequest requestWithExternalId(String externalId) {
        return new LineRequest(externalId, NAME, LineType.RAIL, COLORS);
    }

    @Test
    void shouldAcceptRequestWithAllFields() {
        assertThat(violatedPaths(requestWithExternalId(EXTERNAL_ID))).isEmpty();
    }

    @Test
    void shouldAcceptRequestWithoutColors() {
        assertThat(violatedPaths(new LineRequest(EXTERNAL_ID, NAME, LineType.RAIL, null))).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"C1", "  C 1  ", "línea-ñ:1.2_3", "1"})
    void shouldAcceptExternalIdsWithoutSlashesOrControlCharacters(String externalId) {
        assertThat(violatedPaths(requestWithExternalId(externalId))).isEmpty();
    }

    @Test
    void shouldAcceptExternalIdWithTheMaximumLength() {
        assertThat(violatedPaths(requestWithExternalId("a".repeat(IDENTIFIER_MAX_LENGTH)))).isEmpty();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "C/1", "C1\n", "C\t1"})
    void shouldRejectBlankExternalIdOrOneWithSlashesOrControlCharacters(String externalId) {
        assertThat(violatedPaths(requestWithExternalId(externalId))).containsExactly("externalId");
    }

    @Test
    void shouldRejectExternalIdLongerThanTheColumn() {
        assertThat(violatedPaths(requestWithExternalId("a".repeat(IDENTIFIER_MAX_LENGTH + 1))))
                .containsExactly("externalId");
    }

    @Test
    void shouldRejectRequestWithoutNameOrType() {
        assertThat(violatedPaths(new LineRequest(EXTERNAL_ID, null, null, COLORS)))
                .containsExactlyInAnyOrder("name", "type");
    }

    @Test
    void shouldValidateNestedNameAndColors() {
        LineRequest request = new LineRequest(EXTERNAL_ID, new LineNameRequest("a".repeat(256), "b"),
                LineType.BUS, new LineColorsRequest("red", "000000"));

        assertThat(violatedPaths(request)).containsExactlyInAnyOrder("name.shortName", "colors.color");
    }

    @Test
    void shouldBuildLineWithoutIdAndWithTheGivenData() {
        Line line = requestWithExternalId("  C1 ").toLine();

        assertThat(line.getId()).isNull();
        assertThat(line.getExternalId()).isEqualTo(EXTERNAL_ID);
        assertThat(line.getName()).isEqualTo(new LineName("C1", "Cercanías Madrid C1"));
        assertThat(line.getType()).isEqualTo(LineType.RAIL);
        assertThat(line.getColors()).isEqualTo(new LineColors(new HexColor("FF0000"), new HexColor("000000")));
    }

    @Test
    void shouldBuildLineWithDefaultColorsWhenColorsAreMissing() {
        Line line = new LineRequest(EXTERNAL_ID, NAME, LineType.RAIL, null).toLine();

        assertThat(line.getColors()).isEqualTo(LineColors.defaultFor(EXTERNAL_ID));
    }

    @Test
    void shouldBuildCreateLineCommandWithTheMapAndTheInstant() {
        CreateLineCommand command = requestWithExternalId(EXTERNAL_ID).toCommand(MAP, NOW);

        assertThat(command.map()).isEqualTo(MAP);
        assertThat(command.externalId()).isEqualTo(EXTERNAL_ID);
        assertThat(command.name()).isEqualTo(NAME.toDomain());
        assertThat(command.type()).isEqualTo(LineType.RAIL);
        assertThat(command.colors()).isEqualTo(COLORS.toDomain());
        assertThat(command.now()).isEqualTo(NOW);
    }

    @Test
    void shouldBuildCreateLineCommandWithoutColorsWhenColorsAreMissing() {
        CreateLineCommand command = new LineRequest(EXTERNAL_ID, NAME, LineType.RAIL, null).toCommand(MAP, NOW);

        assertThat(command.colors()).isNull();
    }
}
