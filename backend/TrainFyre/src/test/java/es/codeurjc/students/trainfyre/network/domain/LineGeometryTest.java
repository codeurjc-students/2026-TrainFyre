package es.codeurjc.students.trainfyre.network.domain;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LineGeometryTest {

    private static final LinePath OUTWARD = new LinePath(List.of(
            new Coordinate(40.4169, -3.7035), new Coordinate(40.4065, -3.6892)));
    private static final LinePath BRANCH = new LinePath(List.of(
            new Coordinate(40.4065, -3.6892), new Coordinate(40.3924, -3.6585)));

    @Test
    void shouldExposeThePathsInTheGivenOrderWhenThereIsAtLeastOne() {
        assertThat(new LineGeometry(List.of(OUTWARD, BRANCH)).paths()).containsExactly(OUTWARD, BRANCH);
    }

    @Test
    void shouldAcceptASinglePath() {
        assertThat(new LineGeometry(List.of(OUTWARD)).paths()).containsExactly(OUTWARD);
    }

    @Test
    void shouldThrowNullPointerExceptionWhenPathsAreNull() {
        assertThatThrownBy(() -> new LineGeometry(null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldThrowNullPointerExceptionWhenAnyPathIsNull() {
        List<LinePath> paths = Arrays.asList(OUTWARD, null);

        assertThatThrownBy(() -> new LineGeometry(paths)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldThrowIllegalArgumentExceptionWhenThereAreNoPaths() {
        assertThatThrownBy(() -> new LineGeometry(List.of())).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldNotChangeWhenTheGivenListIsModifiedAfterwards() {
        List<LinePath> paths = new ArrayList<>(List.of(OUTWARD));
        LineGeometry geometry = new LineGeometry(paths);

        paths.add(BRANCH);

        assertThat(geometry.paths()).containsExactly(OUTWARD);
    }

    @Test
    void shouldNotAllowChangingItsPaths() {
        LineGeometry geometry = new LineGeometry(List.of(OUTWARD));

        assertThatThrownBy(() -> geometry.paths().add(BRANCH)).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void shouldBeEqualOnlyWhenTheSamePathsComeInTheSameOrder() {
        assertThat(new LineGeometry(List.of(OUTWARD, BRANCH)))
                .isEqualTo(new LineGeometry(List.of(OUTWARD, BRANCH)))
                .hasSameHashCodeAs(new LineGeometry(List.of(OUTWARD, BRANCH)))
                .isNotEqualTo(new LineGeometry(List.of(BRANCH, OUTWARD)))
                .isNotEqualTo(new LineGeometry(List.of(OUTWARD)));
    }
}
