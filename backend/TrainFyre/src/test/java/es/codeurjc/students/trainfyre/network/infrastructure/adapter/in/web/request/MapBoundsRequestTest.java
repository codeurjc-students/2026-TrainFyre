package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.network.application.port.in.command.UpdateMapBoundsCommand;
import es.codeurjc.students.trainfyre.network.application.port.in.ref.MapRef;
import es.codeurjc.students.trainfyre.network.domain.DataSource;
import es.codeurjc.students.trainfyre.network.domain.GeoPoint;
import es.codeurjc.students.trainfyre.network.domain.MapBounds;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Instant;
import java.util.Set;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.common.RequestValidation.violatedPaths;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MapBoundsRequestTest {

    private static final MapRef MAP = new MapRef.BySource(new DataSource("renfe", "cercanias-madrid"));
    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");

    @Test
    void shouldBuildTheBoundsFromTheNamedEdges() {
        MapBounds bounds = new MapBoundsRequest(40.2, -3.9, 40.6, -3.5).toDomain();

        assertThat(bounds).isEqualTo(new MapBounds(new GeoPoint(40.2, -3.9), new GeoPoint(40.6, -3.5)));
    }

    @Test
    void shouldBuildTheCommandWithTheMapTheBoundsAndNow() {
        UpdateMapBoundsCommand command = new MapBoundsRequest(40.2, -3.9, 40.6, -3.5).toCommand(MAP, NOW);

        assertThat(command).isEqualTo(new UpdateMapBoundsCommand(
                MAP, new MapBounds(new GeoPoint(40.2, -3.9), new GeoPoint(40.6, -3.5)), NOW));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("missingEdges")
    void shouldBeInvalidWhenAnyEdgeIsMissing(String edge, MapBoundsRequest request) {
        assertThat(violatedPaths(request)).isEqualTo(Set.of(edge));
    }

    @Test
    void shouldBeValidWhenTheFourEdgesAreGiven() {
        assertThat(violatedPaths(new MapBoundsRequest(40.2, -3.9, 40.6, -3.5))).isEmpty();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("edgesThatTheDomainRejects")
    void shouldThrowIllegalArgumentExceptionWhenTheEdgesDoNotFrameAnArea(String scenario, MapBoundsRequest request) {
        assertThatThrownBy(request::toDomain).isInstanceOf(IllegalArgumentException.class);
    }

    private static Stream<Arguments> missingEdges() {
        return Stream.of(
                Arguments.of("south", new MapBoundsRequest(null, -3.9, 40.6, -3.5)),
                Arguments.of("west", new MapBoundsRequest(40.2, null, 40.6, -3.5)),
                Arguments.of("north", new MapBoundsRequest(40.2, -3.9, null, -3.5)),
                Arguments.of("east", new MapBoundsRequest(40.2, -3.9, 40.6, null)));
    }

    private static Stream<Arguments> edgesThatTheDomainRejects() {
        return Stream.of(
                Arguments.of("south is north of north", new MapBoundsRequest(41.0, -3.9, 40.6, -3.5)),
                Arguments.of("west is east of east", new MapBoundsRequest(40.2, -3.0, 40.6, -3.5)),
                Arguments.of("latitude out of range", new MapBoundsRequest(40.2, -3.9, 90.5, -3.5)),
                Arguments.of("longitude out of range", new MapBoundsRequest(40.2, -3.9, 40.6, 180.5)));
    }
}
