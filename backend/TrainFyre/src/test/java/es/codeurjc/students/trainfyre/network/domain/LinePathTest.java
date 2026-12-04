package es.codeurjc.students.trainfyre.network.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LinePathTest {

    private static final Coordinate SOL = new Coordinate(40.4169, -3.7035);
    private static final Coordinate ATOCHA = new Coordinate(40.4065, -3.6892);
    private static final Coordinate VALLECAS = new Coordinate(40.3924, -3.6585);

    @Test
    void shouldExposeThePointsInTheGivenOrderWhenThereAreAtLeastTwo() {
        assertThat(new LinePath(List.of(SOL, ATOCHA, VALLECAS)).points()).containsExactly(SOL, ATOCHA, VALLECAS);
    }

    @Test
    void shouldThrowNullPointerExceptionWhenPointsAreNull() {
        assertThatThrownBy(() -> new LinePath(null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldThrowNullPointerExceptionWhenAnyPointIsNull() {
        List<Coordinate> points = Arrays.asList(SOL, null, VALLECAS);

        assertThatThrownBy(() -> new LinePath(points)).isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("tooFewPoints")
    void shouldThrowIllegalArgumentExceptionWhenThereAreFewerThanTwoPoints(String scenario, List<Coordinate> points) {
        assertThatThrownBy(() -> new LinePath(points)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldNotChangeWhenTheGivenListIsModifiedAfterwards() {
        List<Coordinate> points = new ArrayList<>(List.of(SOL, ATOCHA));
        LinePath path = new LinePath(points);

        points.add(VALLECAS);

        assertThat(path.points()).containsExactly(SOL, ATOCHA);
    }

    @Test
    void shouldNotAllowChangingItsPoints() {
        LinePath path = new LinePath(List.of(SOL, ATOCHA));

        assertThatThrownBy(() -> path.points().add(VALLECAS)).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void shouldBeEqualOnlyWhenTheSamePointsComeInTheSameOrder() {
        LinePath path = new LinePath(List.of(SOL, ATOCHA, VALLECAS));

        assertThat(path)
                .isEqualTo(new LinePath(List.of(SOL, ATOCHA, VALLECAS)))
                .hasSameHashCodeAs(new LinePath(List.of(SOL, ATOCHA, VALLECAS)))
                .isNotEqualTo(new LinePath(List.of(VALLECAS, ATOCHA, SOL)))
                .isNotEqualTo(new LinePath(List.of(SOL, VALLECAS, ATOCHA)));
    }

    static Stream<Arguments> tooFewPoints() {
        return Stream.of(
                Arguments.of("no points", List.of()),
                Arguments.of("one point", List.of(SOL)));
    }
}
