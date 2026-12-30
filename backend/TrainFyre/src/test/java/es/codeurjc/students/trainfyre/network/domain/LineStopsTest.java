package es.codeurjc.students.trainfyre.network.domain;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LineStopsTest {

    private static final StopSequence OUTBOUND = new StopSequence(null, List.of("A", "B", "C"));

    @Test
    void shouldKeepItsSequencesAndAllItsStops() {
        LineStops stops = new LineStops(List.of(OUTBOUND), List.of("A", "B", "C", "D"));

        assertThat(stops.sequences()).containsExactly(OUTBOUND);
        assertThat(stops.stopExternalIds()).containsExactly("A", "B", "C", "D");
    }

    @Test
    void shouldRejectNoSequences() {
        List<String> stops = List.of("A", "B");

        assertThatThrownBy(() -> new LineStops(List.of(), stops)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectARepeatedStop() {
        List<StopSequence> sequences = List.of(OUTBOUND);
        List<String> stops = List.of("A", "B", "C", "A");

        assertThatThrownBy(() -> new LineStops(sequences, stops)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectASequenceWithAStopThatIsNotOfTheLine() {
        List<StopSequence> sequences = List.of(OUTBOUND);
        List<String> stops = List.of("A", "B");

        assertThatThrownBy(() -> new LineStops(sequences, stops)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectNullValues() {
        List<StopSequence> sequences = List.of(OUTBOUND);
        List<String> stops = List.of("A", "B", "C");

        assertThatThrownBy(() -> new LineStops(null, stops)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new LineStops(sequences, null)).isInstanceOf(NullPointerException.class);
    }
}
