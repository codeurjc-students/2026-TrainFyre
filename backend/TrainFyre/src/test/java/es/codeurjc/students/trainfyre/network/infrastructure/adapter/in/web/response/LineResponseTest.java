package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.network.domain.GeoPoint;
import es.codeurjc.students.trainfyre.network.domain.HexColor;
import es.codeurjc.students.trainfyre.network.domain.Line;
import es.codeurjc.students.trainfyre.network.domain.LineData;
import es.codeurjc.students.trainfyre.network.domain.LineColors;
import es.codeurjc.students.trainfyre.network.domain.LineGeometry;
import es.codeurjc.students.trainfyre.network.domain.LineId;
import es.codeurjc.students.trainfyre.network.domain.LineName;
import es.codeurjc.students.trainfyre.network.domain.LinePath;
import es.codeurjc.students.trainfyre.network.domain.LineType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class LineResponseTest {

    private static final LineColors COLORS = new LineColors(new HexColor("#ff0000"), new HexColor("000000"));

    private static Line line(long id, String externalId, String shortName) {
        return Line.reconstitute(new LineId(id), externalId, new LineData(new LineName(shortName, "Long " + shortName), LineType.RAIL, COLORS));
    }

    @Test
    void shouldExposeTheLineDataWithPlainValues() {
        LineResponse response = LineResponse.from(Line.reconstitute(new LineId(7L), "c-1", new LineData(new LineName("C1", "Cercanías C1"), LineType.METRO, COLORS)));

        assertThat(response).isEqualTo(new LineResponse(7L, "c-1", "C1", "Cercanías C1", LineType.METRO,
                "FF0000", "000000", false));
    }

    @Test
    void shouldTellWhetherTheLineHasAGeometryWithoutExposingIt() {
        LineGeometry geometry = new LineGeometry(List.of(new LinePath(List.of(new GeoPoint(40.4, -3.7), new GeoPoint(40.5, -3.6)))));
        Line withGeometry = Line.reconstitute(new LineId(7L), "c-1", new LineData(new LineName("C1", "Cercanías C1"), LineType.METRO, COLORS, geometry, null));
        Line withoutGeometry = Line.reconstitute(new LineId(8L), "c-2", new LineData(new LineName("C2", "Cercanías C2"), LineType.METRO, COLORS));

        assertThat(LineResponse.from(withGeometry).hasGeometry()).isTrue();
        assertThat(LineResponse.from(withoutGeometry).hasGeometry()).isFalse();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("linesInAnyOrderAndTheirNaturalOrder")
    void shouldSortLinesByShortNameInNaturalOrderIgnoringCase(String scenario, List<Line> lines,
                                                              List<String> expectedExternalIds) {
        List<LineResponse> responses = LineResponse.fromAll(lines);

        assertThat(responses).extracting(LineResponse::externalId).containsExactlyElementsOf(expectedExternalIds);
    }

    @Test
    void shouldSortByExternalIdInNaturalOrderWhenShortNamesAreEqual() {
        List<Line> lines = List.of(line(1, "10", "C1"), line(2, "2", "C1"), line(3, "1", "C1"));

        assertThat(LineResponse.fromAll(lines)).extracting(LineResponse::externalId)
                .containsExactly("1", "2", "10");
    }

    @Test
    void shouldReturnNoResponsesWhenThereAreNoLines() {
        assertThat(LineResponse.fromAll(List.of())).isEmpty();
    }

    private static Stream<Arguments> linesInAnyOrderAndTheirNaturalOrder() {
        return Stream.of(
                Arguments.of("numbers inside the name", List.of(line(1, "a", "C10"), line(2, "b", "C2"),
                        line(3, "c", "C1")), List.of("c", "b", "a")),
                Arguments.of("letters ignoring case", List.of(line(1, "a", "b"), line(2, "b", "A"),
                        line(3, "c", "c")), List.of("b", "a", "c")),
                Arguments.of("number and letter suffixes", List.of(line(1, "a", "L10"), line(2, "b", "L2b"),
                        line(3, "c", "L2a")), List.of("c", "b", "a")),
                Arguments.of("names that are only numbers", List.of(line(1, "a", "100"), line(2, "b", "9")),
                        List.of("b", "a"))
        );
    }
}
