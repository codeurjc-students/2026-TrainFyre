package es.codeurjc.students.trainfyre.trips.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Instant;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class CallsTest {

    private static final Instant SEVEN = Instant.parse("2026-12-28T07:00:00Z");

    /** A stop every ten minutes. The ones in lower case are skipped. */
    private static Calls calls(String stops) {
        return new Calls(IntStream.range(0, stops.length()).mapToObj(position -> {
            String stop = stops.substring(position, position + 1);
            Instant hour = SEVEN.plusSeconds(600L * position);

            return Call.of(new PlannedCall(stop.toUpperCase(), hour, hour)).withSkipped(!stop.equals(stop.toUpperCase()));
        }).toList());
    }

    @ParameterizedTest(name = "{1} from {2} in {0}: {3}")
    @CsvSource({"ABCA, A, 0, 0", "ABCA, A, 1, 3", "ABCA, B, 1, 1", "ABCA, B, 2, ", "ABCA, Z, 0, "})
    void shouldFindTheNextTimeThatItPassesByAStop(String stops, String stop, int from, Integer position) {
        assertThat(calls(stops).find(stop, from).orElse(null)).isEqualTo(position);
    }

    @ParameterizedTest(name = "after {1} in {0}: {2}")
    @CsvSource({"ABCD, 0, 1", "AbcD, 0, 3", "ABCd, 2, ", "ABCD, 3, "})
    void shouldNotTakeASkippedStopAsTheNextOne(String stops, int position, Integer next) {
        assertThat(calls(stops).nextStopAfter(position).orElse(null)).isEqualTo(next);
    }

    @ParameterizedTest(name = "from {1} to {2} in {0}: {3}")
    @CsvSource({"ABCD, 1, 1, true", "ABCD, 1, 2, true", "ABCD, 1, 3, false", "ABcD, 1, 3, true", "ABCD, 2, 1, false"})
    void shouldTellWhetherAStopIsTheSameOneOrTheNextOne(String stops, int from, int to, boolean expected) {
        assertThat(calls(stops).isSameOrNext(from, to)).isEqualTo(expected);
    }

    @Test
    void shouldFindTheLastOneWhereItWasSeenArrivingOrLeaving() {
        Calls measured = calls("ABCD").with(1, call -> call.withDeparture(SEVEN)).with(2, call -> call.withArrival(SEVEN));

        assertThat(measured.lastMeasured()).contains(2);
        assertThat(calls("ABCD").lastMeasured()).isEmpty();
    }

    @Test
    void shouldChangeOnlyOneStopAndKeepTheOriginal() {
        Calls original = calls("ABC");

        Calls changed = original.with(1, call -> call.withSkipped(true));

        assertThat(changed).isEqualTo(calls("AbC"));
        assertThat(original).isEqualTo(calls("ABC"));
    }
}
