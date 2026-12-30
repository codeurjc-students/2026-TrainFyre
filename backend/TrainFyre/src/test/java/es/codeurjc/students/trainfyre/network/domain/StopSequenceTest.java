package es.codeurjc.students.trainfyre.network.domain;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StopSequenceTest {

    @Test
    void shouldKeepItsHeadsignAndItsStopsInOrder() {
        StopSequence sequence = new StopSequence(" Las Rosas ", List.of("B", "A", "C"));

        assertThat(sequence.headsign()).isEqualTo("Las Rosas");
        assertThat(sequence.stopExternalIds()).containsExactly("B", "A", "C");
    }

    @ParameterizedTest(name = "[{index}] headsign=''{0}''")
    @NullSource
    @ValueSource(strings = {"", " "})
    void shouldHaveNoHeadsignWhenTheProviderDoesNotGiveIt(String headsign) {
        assertThat(new StopSequence(headsign, List.of("A", "B")).headsign()).isNull();
    }

    @Test
    void shouldPassTwiceThroughAStopBecauseALineMayBeCircular() {
        assertThat(new StopSequence(null, List.of("A", "B", "C", "A")).stopExternalIds()).containsExactly("A", "B", "C", "A");
    }

    @Test
    void shouldNotChangeWhenTheGivenStopsChange() {
        List<String> stops = new ArrayList<>(List.of("A", "B"));
        StopSequence sequence = new StopSequence(null, stops);

        stops.add("C");

        assertThat(sequence.stopExternalIds()).containsExactly("A", "B");
    }

    @Test
    void shouldRejectLessThanTwoStops() {
        List<String> oneStop = List.of("A");

        assertThatThrownBy(() -> new StopSequence(null, oneStop)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectNullStops() {
        assertThatThrownBy(() -> new StopSequence(null, null)).isInstanceOf(NullPointerException.class);
    }
}
