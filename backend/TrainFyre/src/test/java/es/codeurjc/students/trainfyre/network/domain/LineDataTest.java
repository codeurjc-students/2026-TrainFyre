package es.codeurjc.students.trainfyre.network.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LineDataTest {

    private static final LineName NAME = new LineName("C5", "Móstoles - Humanes");
    private static final LineName NEW_NAME = new LineName("C5", "Humanes - Móstoles");
    private static final LineType TYPE = LineType.RAIL;
    private static final LineType NEW_TYPE = LineType.METRO;
    private static final LineColors COLORS = new LineColors(new HexColor("FFFF00"), new HexColor("000000"));
    private static final LineColors NEW_COLORS = new LineColors(new HexColor("00FF00"), new HexColor("FFFFFF"));
    private static final LineGeometry GEOMETRY = geometryTo(40.1);
    private static final LineGeometry NEW_GEOMETRY = geometryTo(40.2);
    private static final LineStops STOPS = stopsOf("1", "2");
    private static final LineStops NEW_STOPS = stopsOf("1", "3");
    private static final LineData DATA = new LineData(NAME, TYPE, COLORS, GEOMETRY, STOPS);

    private static LineGeometry geometryTo(double latitude) {
        return new LineGeometry(List.of(new LinePath(List.of(new GeoPoint(40.0, -3.7), new GeoPoint(latitude, -3.8)))));
    }

    private static LineStops stopsOf(String... externalIds) {
        return new LineStops(List.of(new StopSequence("Humanes", List.of(externalIds))), List.of(externalIds));
    }

    static Stream<Arguments> incompleteData() {
        return Stream.of(
                Arguments.of("name", (Executable) () -> new LineData(null, TYPE, COLORS)),
                Arguments.of("type", (Executable) () -> new LineData(NAME, null, COLORS)),
                Arguments.of("colors", (Executable) () -> new LineData(NAME, TYPE, null)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("incompleteData")
    void shouldNeedItsNameItsTypeAndItsColors(String missing, Executable creation) {
        assertThatThrownBy(creation::execute).isInstanceOf(NullPointerException.class).hasMessageContaining(missing);
    }

    @Test
    void shouldHaveNoGeometryNorStopsWhenTheyAreNotGiven() {
        assertThat(new LineData(NAME, TYPE, COLORS)).isEqualTo(new LineData(NAME, TYPE, COLORS, null, null));
    }

    @Test
    void shouldBecomeWhatTheProviderReports() {
        LineData reported = new LineData(NEW_NAME, NEW_TYPE, NEW_COLORS, NEW_GEOMETRY, NEW_STOPS);

        assertThat(DATA.reportedAs(reported)).isEqualTo(reported);
    }

    @Test
    void shouldKeepTheGeometryAndTheStopsThatTheProviderDoesNotReport() {
        LineData reported = new LineData(NEW_NAME, NEW_TYPE, NEW_COLORS);

        assertThat(DATA.reportedAs(reported)).isEqualTo(new LineData(NEW_NAME, NEW_TYPE, NEW_COLORS, GEOMETRY, STOPS));
    }

    @Test
    void shouldStayWithoutGeometryNorStopsWhenNobodyHasGivenThem() {
        LineData data = new LineData(NAME, TYPE, COLORS);

        assertThat(data.reportedAs(data)).isEqualTo(data);
    }

    static Stream<Arguments> changes() {
        return Stream.of(
                Arguments.of(new LineChanges(NEW_NAME, null, null, null, null), new LineData(NEW_NAME, TYPE, COLORS, GEOMETRY, STOPS)),
                Arguments.of(new LineChanges(null, NEW_TYPE, null, null, null), new LineData(NAME, NEW_TYPE, COLORS, GEOMETRY, STOPS)),
                Arguments.of(new LineChanges(null, null, NEW_COLORS, null, null), new LineData(NAME, TYPE, NEW_COLORS, GEOMETRY, STOPS)),
                Arguments.of(new LineChanges(null, null, null, NEW_GEOMETRY, null), new LineData(NAME, TYPE, COLORS, NEW_GEOMETRY, STOPS)),
                Arguments.of(new LineChanges(null, null, null, null, NEW_STOPS), new LineData(NAME, TYPE, COLORS, GEOMETRY, NEW_STOPS)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("changes")
    void shouldOnlyReplaceWhatTheChangesDeclare(LineChanges changes, LineData expected) {
        assertThat(DATA.with(changes)).isEqualTo(expected);
    }

    @Test
    void shouldGiveAGeometryAndStopsToALineThatHadNone() {
        assertThat(new LineData(NAME, TYPE, COLORS).with(new LineChanges(null, null, null, GEOMETRY, STOPS))).isEqualTo(DATA);
    }

    @Test
    void shouldOnlyLoseItsGeometryWhenItIsRemoved() {
        assertThat(DATA.withoutGeometry()).isEqualTo(new LineData(NAME, TYPE, COLORS, null, STOPS));
    }
}
