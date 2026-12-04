package es.codeurjc.students.trainfyre.network.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MapBoundsTest {

    private static final Coordinate SOUTH_WEST = new Coordinate(40.0, -4.0);
    private static final Coordinate NORTH_EAST = new Coordinate(41.0, -3.0);

    @Test
    void shouldExposeBothCornersWhenSouthWestIsNotPastNorthEast() {
        MapBounds bounds = new MapBounds(SOUTH_WEST, NORTH_EAST);

        assertThat(bounds.southWest()).isEqualTo(SOUTH_WEST);
        assertThat(bounds.northEast()).isEqualTo(NORTH_EAST);
    }

    @Test
    void shouldAcceptBoundsThatAreASinglePoint() {
        assertThat(new MapBounds(SOUTH_WEST, SOUTH_WEST).northEast()).isEqualTo(SOUTH_WEST);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidNullArguments")
    void shouldThrowNullPointerExceptionWhenAnyCornerIsNull(String scenario, Coordinate southWest, Coordinate northEast) {
        assertThatThrownBy(() -> new MapBounds(southWest, northEast)).isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invertedCorners")
    void shouldThrowIllegalArgumentExceptionWhenSouthWestIsPastNorthEast(String scenario, Coordinate southWest, Coordinate northEast) {
        assertThatThrownBy(() -> new MapBounds(southWest, northEast)).isInstanceOf(IllegalArgumentException.class);
    }

    static Stream<Arguments> invalidNullArguments() {
        return Stream.of(
                Arguments.of("null south west", null, NORTH_EAST),
                Arguments.of("null north east", SOUTH_WEST, null));
    }

    static Stream<Arguments> invertedCorners() {
        return Stream.of(
                Arguments.of("south west is north of north east", new Coordinate(42.0, -4.0), NORTH_EAST),
                Arguments.of("south west is east of north east", new Coordinate(40.0, -2.0), NORTH_EAST));
    }
}
