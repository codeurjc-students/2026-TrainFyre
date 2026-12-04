package es.codeurjc.students.trainfyre.network.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GeoPointTest {

    private static final double LATITUDE = 40.4168;
    private static final double LONGITUDE = -3.7038;

    @Test
    void shouldExposeLatitudeAndLongitudeWhenTheyAreInRange() {
        GeoPoint point = new GeoPoint(LATITUDE, LONGITUDE);

        assertThat(point.latitude()).isEqualTo(LATITUDE);
        assertThat(point.longitude()).isEqualTo(LONGITUDE);
    }

    @ParameterizedTest(name = "latitude {0}, longitude {1}")
    @MethodSource("pointsOnTheLimits")
    void shouldAcceptPointsOnTheLimitsOfTheRange(double latitude, double longitude) {
        assertThat(new GeoPoint(latitude, longitude)).isEqualTo(new GeoPoint(latitude, longitude));
    }

    @ParameterizedTest(name = "latitude {0}")
    @ValueSource(doubles = {90.0001, -90.0001, 1000, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void shouldThrowIllegalArgumentExceptionWhenLatitudeIsOutOfRangeOrNotANumber(double latitude) {
        assertThatThrownBy(() -> new GeoPoint(latitude, LONGITUDE))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest(name = "longitude {0}")
    @ValueSource(doubles = {180.0001, -180.0001, 1000, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void shouldThrowIllegalArgumentExceptionWhenLongitudeIsOutOfRangeOrNotANumber(double longitude) {
        assertThatThrownBy(() -> new GeoPoint(LATITUDE, longitude))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldBeEqualWhenLatitudeAndLongitudeAreTheSame() {
        assertThat(new GeoPoint(LATITUDE, LONGITUDE))
                .isEqualTo(new GeoPoint(LATITUDE, LONGITUDE))
                .hasSameHashCodeAs(new GeoPoint(LATITUDE, LONGITUDE))
                .isNotEqualTo(new GeoPoint(LONGITUDE, LATITUDE));
    }

    static Stream<Arguments> pointsOnTheLimits() {
        return Stream.of(
                Arguments.of(90.0, 180.0),
                Arguments.of(-90.0, -180.0),
                Arguments.of(0.0, 0.0));
    }
}
