package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.network.application.port.in.command.UpdateLineCommand;
import es.codeurjc.students.trainfyre.network.application.port.in.ref.LineRef;
import es.codeurjc.students.trainfyre.network.application.port.in.ref.MapRef;
import es.codeurjc.students.trainfyre.network.domain.DataSource;
import es.codeurjc.students.trainfyre.network.domain.GeoPoint;
import es.codeurjc.students.trainfyre.network.domain.LineChanges;
import es.codeurjc.students.trainfyre.network.domain.LineGeometry;
import es.codeurjc.students.trainfyre.network.domain.LinePath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.common.RequestValidation.violatedPaths;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LineGeometryRequestTest {

    private static final MapRef MAP = new MapRef.BySource(new DataSource("renfe", "cercanias-madrid"));
    private static final LineRef LINE = new LineRef.ByExternalId("C1");
    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");
    private static final List<List<Double>> PATH = List.of(List.of(-3.7, 40.4), List.of(-3.6, 40.5));
    private static final LinePath EXPECTED_PATH = new LinePath(List.of(new GeoPoint(40.4, -3.7), new GeoPoint(40.5, -3.6)));

    @Test
    void shouldReadAMultiLineStringSwappingLongitudeAndLatitudeAndKeepingTheOrderOfPathsAndPoints() {
        List<List<Double>> other = List.of(List.of(-4.0, 41.0), List.of(-4.1, 41.1));

        LineGeometry geometry = new LineGeometryRequest("MultiLineString", List.of(PATH, other)).toDomain();

        assertThat(geometry.paths()).containsExactly(
                EXPECTED_PATH,
                new LinePath(List.of(new GeoPoint(41.0, -4.0), new GeoPoint(41.1, -4.1))));
    }

    @Test
    void shouldReadALineStringAsAGeometryWithASinglePath() {
        assertThat(new LineGeometryRequest("LineString", PATH).toDomain().paths()).containsExactly(EXPECTED_PATH);
    }

    @Test
    void shouldIgnoreTheAltitudeOfAPoint() {
        List<List<Double>> withAltitude = List.of(List.of(-3.7, 40.4, 650.0), List.of(-3.6, 40.5, 660.0));

        assertThat(new LineGeometryRequest("LineString", withAltitude).toDomain().paths()).containsExactly(EXPECTED_PATH);
    }

    @Test
    void shouldReadIntegerCoordinates() {
        LineGeometry geometry = new LineGeometryRequest("LineString", List.of(List.of(-3, 40), List.of(-4, 41))).toDomain();

        assertThat(geometry.paths().getFirst().points()).containsExactly(new GeoPoint(40.0, -3.0), new GeoPoint(41.0, -4.0));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("geometriesThatAreNotValid")
    void shouldThrowIllegalArgumentExceptionWhenTheGeometryIsNotAValidLineOrMultiLine(String scenario, LineGeometryRequest request) {
        assertThatThrownBy(request::toDomain).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldThrowIllegalArgumentExceptionWhenTheGeometryHasMorePointsThanTheLimit() {
        List<List<Double>> tooManyPoints = new ArrayList<>();
        for (int i = 0; i <= NetworkConstraints.MAX_GEOMETRY_POINTS; i++) {
            tooManyPoints.add(List.of(-3.0 - i * 1e-6, 40.0));
        }

        assertThatThrownBy(() -> new LineGeometryRequest("LineString", tooManyPoints).toDomain())
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldBuildTheCommandThatSetsTheGeometryAndChangesNothingElse() {
        UpdateLineCommand command = new LineGeometryRequest("LineString", PATH).toCommand(MAP, LINE, NOW);

        assertThat(command).isEqualTo(new UpdateLineCommand(
                MAP, LINE, new LineChanges(null, null, null, new LineGeometry(List.of(EXPECTED_PATH))), NOW));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidShapes")
    void shouldBeInvalidWhenTheTypeOrTheCoordinatesAreMissing(String field, LineGeometryRequest request) {
        assertThat(violatedPaths(request)).isEqualTo(Set.of(field));
    }

    private static Stream<Arguments> invalidShapes() {
        return Stream.of(
                Arguments.of("type", new LineGeometryRequest(" ", PATH)),
                Arguments.of("coordinates", new LineGeometryRequest("LineString", null)));
    }

    private static Stream<Arguments> geometriesThatAreNotValid() {
        return Stream.of(
                Arguments.of("unknown type", new LineGeometryRequest("Point", PATH)),
                Arguments.of("type with another case", new LineGeometryRequest("multilinestring", List.of(PATH))),
                Arguments.of("no paths", new LineGeometryRequest("MultiLineString", List.of())),
                Arguments.of("path with one point", new LineGeometryRequest("LineString", List.of(List.of(-3.7, 40.4)))),
                Arguments.of("point with one value", new LineGeometryRequest("LineString", List.of(List.of(-3.7), List.of(-3.6, 40.5)))),
                Arguments.of("point that is not a list", new LineGeometryRequest("LineString", List.of("a", "b"))),
                Arguments.of("coordinate that is not a number", new LineGeometryRequest("LineString", List.of(List.of("x", 40.4), List.of(-3.6, 40.5)))),
                Arguments.of("null point", new LineGeometryRequest("LineString", Arrays.asList(null, List.of(-3.6, 40.5)))),
                Arguments.of("multi line string with the depth of a line string", new LineGeometryRequest("MultiLineString", PATH)),
                Arguments.of("latitude out of range", new LineGeometryRequest("LineString", List.of(List.of(-3.7, 95.0), List.of(-3.6, 40.5)))),
                Arguments.of("longitude out of range", new LineGeometryRequest("LineString", List.of(List.of(-183.0, 40.4), List.of(-3.6, 40.5)))));
    }
}
