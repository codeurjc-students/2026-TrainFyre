package es.codeurjc.students.trainfyre.network.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CoordinateTest {

    private static final double LATITUDE = 40.4168;
    private static final double LONGITUDE = -3.7038;

    @Test
    void shouldExposeLatitudeAndLongitudeWhenTheyAreInRange() {
        Coordinate coordinate = new Coordinate(LATITUDE, LONGITUDE);

        assertThat(coordinate.latitude()).isEqualTo(LATITUDE);
        assertThat(coordinate.longitude()).isEqualTo(LONGITUDE);
    }

    @ParameterizedTest(name = "latitude {0}, longitude {1}")
    @MethodSource("coordinatesOnTheLimits")
    void shouldAcceptCoordinatesOnTheLimitsOfTheRange(double latitude, double longitude) {
        assertThat(new Coordinate(latitude, longitude)).isEqualTo(new Coordinate(latitude, longitude));
    }

    @ParameterizedTest(name = "latitude {0}")
    @ValueSource(doubles = {90.0001, -90.0001, 1000, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void shouldThrowIllegalArgumentExceptionWhenLatitudeIsOutOfRangeOrNotANumber(double latitude) {
        assertThatThrownBy(() -> new Coordinate(latitude, LONGITUDE))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest(name = "longitude {0}")
    @ValueSource(doubles = {180.0001, -180.0001, 1000, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void shouldThrowIllegalArgumentExceptionWhenLongitudeIsOutOfRangeOrNotANumber(double longitude) {
        assertThatThrownBy(() -> new Coordinate(LATITUDE, longitude))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldBeEqualWhenLatitudeAndLongitudeAreTheSame() {
        assertThat(new Coordinate(LATITUDE, LONGITUDE))
                .isEqualTo(new Coordinate(LATITUDE, LONGITUDE))
                .hasSameHashCodeAs(new Coordinate(LATITUDE, LONGITUDE))
                .isNotEqualTo(new Coordinate(LONGITUDE, LATITUDE));
    }

    static Stream<Arguments> coordinatesOnTheLimits() {
        return Stream.of(
                Arguments.of(90.0, 180.0),
                Arguments.of(-90.0, -180.0),
                Arguments.of(0.0, 0.0));
    }
}
