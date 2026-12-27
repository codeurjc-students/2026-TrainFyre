package es.codeurjc.students.trainfyre.trips.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Instant;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PlannedCallTest {

    private static final String STOP = "35012";
    private static final Instant ARRIVAL = Instant.parse("2026-12-28T07:10:00Z");
    private static final Instant DEPARTURE = ARRIVAL.plusSeconds(60);

    @Test
    void shouldKeepItsValuesWhenTheyAreValid() {
        PlannedCall call = new PlannedCall(STOP, ARRIVAL, DEPARTURE);

        assertThat(call.stopExternalId()).isEqualTo(STOP);
        assertThat(call.arrival()).isEqualTo(ARRIVAL);
        assertThat(call.departure()).isEqualTo(DEPARTURE);
    }

    static Stream<Executable> nullValues() {
        return Stream.of(
                () -> new PlannedCall(null, ARRIVAL, DEPARTURE),
                () -> new PlannedCall(STOP, null, DEPARTURE),
                () -> new PlannedCall(STOP, ARRIVAL, null));
    }

    @ParameterizedTest(name = "null value {index}")
    @MethodSource("nullValues")
    void shouldRejectNullValues(Executable creation) {
        assertThatThrownBy(creation::execute).isInstanceOf(NullPointerException.class);
    }

    static Stream<Executable> invalidValues() {
        return Stream.of(
                () -> new PlannedCall(" ", ARRIVAL, DEPARTURE),
                () -> new PlannedCall(STOP, DEPARTURE, ARRIVAL));
    }

    @ParameterizedTest(name = "invalid value {index}")
    @MethodSource("invalidValues")
    void shouldRejectABlankStopAndADepartureBeforeTheArrival(Executable creation) {
        assertThatThrownBy(creation::execute).isInstanceOf(IllegalArgumentException.class);
    }
}
