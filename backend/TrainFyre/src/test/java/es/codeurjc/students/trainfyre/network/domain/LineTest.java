package es.codeurjc.students.trainfyre.network.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LineTest {

    private static final LineId ID = new LineId(1L);
    private static final String EXTERNAL_ID = "L1";
    private static final LineName NAME = new LineName("L1", "Line 1");
    private static final LineType TYPE = LineType.METRO;
    private static final LineColors COLORS = new LineColors(new HexColor("FF0000"), new HexColor("FFFFFF"));
    private static final LineGeometry GEOMETRY =
            new LineGeometry(List.of(new LinePath(List.of(new GeoPoint(40.0, -3.0), new GeoPoint(40.1, -3.1)))));
    private static final LineData DATA = new LineData(NAME, TYPE, COLORS, GEOMETRY, null);
    private static final HexColor BLACK = new HexColor("000000");
    private static final int CONSECUTIVE_LINES = 10;

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidNullArguments")
    void shouldThrowNullPointerExceptionWhenRequiredArgumentIsNull(
            String scenario, String externalId, LineName name, LineType type) {
        assertThatThrownBy(() -> Line.createLine(externalId, name, type, COLORS))
                .isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest(name = "externalId = \"{0}\"")
    @MethodSource("blankExternalIds")
    void shouldThrowIllegalArgumentExceptionWhenExternalIdIsEmptyOrBlank(String externalId) {
        assertThatThrownBy(() -> Line.createLine(externalId, NAME, TYPE, COLORS))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest(name = "externalId = \"{0}\"")
    @MethodSource("paddedExternalIds")
    void shouldStripExternalIdWhenItHasSurroundingWhitespace(String externalId) {
        Line line = Line.createLine(externalId, NAME, TYPE, COLORS);

        assertThat(line.getExternalId()).isEqualTo(EXTERNAL_ID);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidReconstitutionNullArguments")
    void shouldThrowNullPointerExceptionWhenAnyReconstitutionArgumentIsNull(
            String scenario, LineId id, String externalId, LineData data) {
        assertThatThrownBy(() -> Line.reconstitute(id, externalId, data))
                .isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest(name = "externalId = \"{0}\"")
    @MethodSource("blankExternalIds")
    void shouldThrowIllegalArgumentExceptionWhenReconstitutedExternalIdIsEmptyOrBlank(String externalId) {
        assertThatThrownBy(() -> Line.reconstitute(ID, externalId, DATA))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest(name = "externalId = \"{0}\"")
    @MethodSource("paddedExternalIds")
    void shouldStripExternalIdWhenReconstitutingWithSurroundingWhitespace(String externalId) {
        Line line = Line.reconstitute(ID, externalId, DATA);

        assertThat(line.getExternalId()).isEqualTo(EXTERNAL_ID);
    }

    @Test
    void shouldKeepGivenIdAndDataWhenReconstituting() {
        Line line = Line.reconstitute(ID, EXTERNAL_ID, DATA);

        assertThat(line.getId()).isEqualTo(ID);
        assertThat(line.getExternalId()).isEqualTo(EXTERNAL_ID);
        assertThat(line.getData()).isEqualTo(DATA);
    }

    @Test
    void shouldCreateLineWithTheGivenDataAndWithoutId() {
        Line line = Line.createLine(EXTERNAL_ID, DATA);

        assertThat(line.getId()).isNull();
        assertThat(line.getExternalId()).isEqualTo(EXTERNAL_ID);
        assertThat(line.getData()).isEqualTo(DATA);
    }

    @Test
    void shouldHaveNoGeometryNorStopsWhenTheLineIsCreatedWithoutThem() {
        Line line = Line.createLine(EXTERNAL_ID, NAME, TYPE, COLORS);

        assertThat(line.getGeometry()).isNull();
        assertThat(line.getStops()).isNull();
    }

    @Test
    void shouldCreateLineWithGivenValuesAndWithoutIdWhenColorsAreInformed() {
        Line line = Line.createLine(EXTERNAL_ID, NAME, TYPE, COLORS);

        assertThat(line.getId()).isNull();
        assertThat(line.getExternalId()).isEqualTo(EXTERNAL_ID);
        assertThat(line.getName()).isEqualTo(NAME);
        assertThat(line.getType()).isEqualTo(TYPE);
        assertThat(line.getColors()).isEqualTo(COLORS);
    }

    @Test
    void shouldCreateLineKeepingRequiredValuesWhenColorsIsNull() {
        Line line = Line.createLine(EXTERNAL_ID, NAME, TYPE, null);

        assertThat(line.getId()).isNull();
        assertThat(line.getExternalId()).isEqualTo(EXTERNAL_ID);
        assertThat(line.getName()).isEqualTo(NAME);
        assertThat(line.getType()).isEqualTo(TYPE);
    }

    @Test
    void shouldGenerateColorsWithBlackTextWhenColorsIsNull() {
        Line line = lineWithoutColors(EXTERNAL_ID);

        assertThat(line.getColors()).isNotNull();
        assertThat(line.getColors().textColor()).isEqualTo(BLACK);
    }

    @Test
    void shouldGenerateSameColorsWhenExternalIdIsTheSame() {
        LineColors first = lineWithoutColors(EXTERNAL_ID).getColors();
        LineColors second = lineWithoutColors(EXTERNAL_ID).getColors();

        assertThat(first).isNotNull().isEqualTo(second);
    }

    @Test
    void shouldGenerateSameColorsWhenExternalIdOnlyDiffersInSurroundingWhitespace() {
        LineColors stripped = lineWithoutColors(EXTERNAL_ID).getColors();
        LineColors padded = lineWithoutColors("  " + EXTERNAL_ID + "\t").getColors();

        assertThat(stripped).isNotNull().isEqualTo(padded);
    }

    @Test
    void shouldGenerateDifferentBackgroundColorsWhenExternalIdsAreConsecutive() {
        Set<HexColor> backgrounds = IntStream.rangeClosed(1, CONSECUTIVE_LINES)
                .mapToObj(number -> lineWithoutColors("C" + number).getColors())
                .map(colors -> colors == null ? null : colors.color())
                .collect(Collectors.toSet());

        assertThat(backgrounds).doesNotContainNull().hasSize(CONSECUTIVE_LINES);
    }

    private static Line lineWithoutColors(String externalId) {
        return Line.createLine(externalId, NAME, TYPE, null);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("newData")
    void shouldSayWhetherItChangesAndKeepItsIdsWhenItsDataAreReplaced(String scenario, LineData newData, boolean changes) {
        Line line = Line.reconstitute(ID, EXTERNAL_ID, DATA);

        assertThat(line.replaceData(newData)).isEqualTo(changes);

        assertThat(line.getData()).isEqualTo(newData);
        assertThat(line.getId()).isEqualTo(ID);
        assertThat(line.getExternalId()).isEqualTo(EXTERNAL_ID);
    }

    private static Stream<Arguments> newData() {
        return Stream.of(
                Arguments.of("the same data", new LineData(NAME, TYPE, COLORS, GEOMETRY, null), false),
                Arguments.of("another name", new LineData(new LineName("L2", "Line 2"), TYPE, COLORS, GEOMETRY, null), true),
                Arguments.of("no geometry", new LineData(NAME, TYPE, COLORS), true));
    }

    private static Stream<String> blankExternalIds() {
        return Stream.of("", " ", "   ", "\t", "\n", " \t\n ");
    }

    private static Stream<String> paddedExternalIds() {
        return Stream.of(" L1", "L1 ", "  L1\t", "\nL1\n");
    }

    private static Stream<Arguments> invalidReconstitutionNullArguments() {
        return Stream.of(
                Arguments.of("id is null", null, EXTERNAL_ID, DATA),
                Arguments.of("externalId is null", ID, null, DATA),
                Arguments.of("data is null", ID, EXTERNAL_ID, null));
    }

    private static Stream<Arguments> invalidNullArguments() {
        return Stream.of(
                Arguments.of("externalId is null", null, NAME, TYPE),
                Arguments.of("name is null", EXTERNAL_ID, null, TYPE),
                Arguments.of("type is null", EXTERNAL_ID, NAME, null)
        );
    }
}
