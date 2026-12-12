package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic;

import es.codeurjc.students.trainfyre.ingest.domain.GeoPoint;
import es.codeurjc.students.trainfyre.ingest.domain.LineGeometry;
import es.codeurjc.students.trainfyre.ingest.domain.LinePath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GeometrySimplifierTest {

    private static final double TOLERANCE = 5;
    private static final GeoPoint START = new GeoPoint(40.000, -3.000);
    private static final GeoPoint MIDDLE = new GeoPoint(40.001, -3.000);
    private static final GeoPoint END = new GeoPoint(40.002, -3.000);

    private static LineGeometry geometryOf(GeoPoint... points) {
        return new LineGeometry(List.of(new LinePath(List.of(points))));
    }

    @Test
    void shouldRemoveThePointsInAStraightLine() {
        assertThat(GeometrySimplifier.simplify(geometryOf(START, MIDDLE, END), TOLERANCE)).isEqualTo(geometryOf(START, END));
    }

    @Test
    void shouldKeepAPointThatDeviatesMoreThanTheTolerance() {
        GeoPoint corner = new GeoPoint(40.001, -2.999);

        assertThat(GeometrySimplifier.simplify(geometryOf(START, corner, END), TOLERANCE)).isEqualTo(geometryOf(START, corner, END));
    }

    @Test
    void shouldRemoveAPointThatDeviatesLessThanTheToleranceAndKeepItWithASmallerOne() {
        GeoPoint almostStraight = new GeoPoint(40.001, -3.00001);

        assertThat(GeometrySimplifier.simplify(geometryOf(START, almostStraight, END), TOLERANCE)).isEqualTo(geometryOf(START, END));
        assertThat(GeometrySimplifier.simplify(geometryOf(START, almostStraight, END), 0.1)).isEqualTo(geometryOf(START, almostStraight, END));
    }

    @Test
    void shouldKeepThePointsInTheirOrderWhenSeveralAreKept() {
        GeoPoint first = new GeoPoint(40.001, -2.999);
        GeoPoint second = new GeoPoint(40.002, -3.000);
        GeoPoint last = new GeoPoint(40.003, -2.999);

        assertThat(GeometrySimplifier.simplify(geometryOf(START, first, second, last), TOLERANCE))
                .isEqualTo(geometryOf(START, first, second, last));
    }

    @Test
    void shouldKeepAPathOfTwoPointsAsItIs() {
        assertThat(GeometrySimplifier.simplify(geometryOf(START, END), TOLERANCE)).isEqualTo(geometryOf(START, END));
    }

    @Test
    void shouldKeepTheFarthestPointOfAClosedPathWhoseEndsAreTheSame() {
        GeoPoint far = new GeoPoint(40.010, -3.000);

        assertThat(GeometrySimplifier.simplify(geometryOf(START, far, START), TOLERANCE)).isEqualTo(geometryOf(START, far, START));
    }

    @Test
    void shouldSimplifyEveryPathAndKeepTheirOrder() {
        LinePath straight = new LinePath(List.of(START, MIDDLE, END));
        LinePath back = new LinePath(List.of(END, MIDDLE, START));

        assertThat(GeometrySimplifier.simplify(new LineGeometry(List.of(straight, back)), TOLERANCE)).isEqualTo(
                new LineGeometry(List.of(new LinePath(List.of(START, END)), new LinePath(List.of(END, START)))));
    }

    @Test
    void shouldRejectNullGeometry() {
        assertThatThrownBy(() -> GeometrySimplifier.simplify(null, TOLERANCE)).isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest(name = "tolerance={0}")
    @ValueSource(doubles = {0, -1, Double.NaN, Double.NEGATIVE_INFINITY})
    void shouldRejectAToleranceThatIsNotPositive(double tolerance) {
        assertThatThrownBy(() -> GeometrySimplifier.simplify(geometryOf(START, END), tolerance))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
