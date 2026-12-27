package es.codeurjc.students.trainfyre.ingest.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ScheduledCallTest {

    private static final String STOP = "35012";
    private static final Instant ARRIVAL = Instant.parse("2026-12-28T07:10:00Z");
    private static final Instant DEPARTURE = ARRIVAL.plusSeconds(60);

    @Test
    void shouldKeepItsValuesAndStripTheStop() {
        ScheduledCall call = new ScheduledCall(" " + STOP + " ", ARRIVAL, DEPARTURE);

        assertThat(call.stopExternalId()).isEqualTo(STOP);
        assertThat(call.arrival()).isEqualTo(ARRIVAL);
        assertThat(call.departure()).isEqualTo(DEPARTURE);
    }

    @Test
    void shouldAcceptATrainThatLeavesAsSoonAsItArrives() {
        assertThat(new ScheduledCall(STOP, ARRIVAL, ARRIVAL).departure()).isEqualTo(ARRIVAL);
    }

    @Test
    void shouldRejectADepartureBeforeTheArrival() {
        assertThatThrownBy(() -> new ScheduledCall(STOP, DEPARTURE, ARRIVAL)).isInstanceOf(IllegalArgumentException.class);
    }

    static Stream<Executable> nullValues() {
        return Stream.of(
                () -> new ScheduledCall(null, ARRIVAL, DEPARTURE),
                () -> new ScheduledCall(STOP, null, DEPARTURE),
                () -> new ScheduledCall(STOP, ARRIVAL, null));
    }

    @ParameterizedTest(name = "null value {index}")
    @MethodSource("nullValues")
    void shouldRejectNullValues(Executable creation) {
        assertThatThrownBy(creation::execute).isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest(name = "[{index}] stop=''{0}''")
    @ValueSource(strings = {"", " ", "\t"})
    void shouldRejectAnEmptyOrBlankStop(String stop) {
        assertThatThrownBy(() -> new ScheduledCall(stop, ARRIVAL, DEPARTURE)).isInstanceOf(IllegalArgumentException.class);
    }
}
