package es.codeurjc.students.trainfyre.statistics.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Duration;
import java.time.Instant;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ServedTripTest {

    private static final Instant DEPARTURE = Instant.parse("2026-12-28T07:10:00Z");
    private static final Instant ARRIVAL = Instant.parse("2026-12-28T08:00:00Z");

    @Test
    void shouldKeepItsValuesAndNotBeAffectedUntilItIsAssessed() {
        ServedTrip trip = ServedTrip.of("T1", DEPARTURE, ARRIVAL, true, 2, new FinalDelay(Duration.ofMinutes(4), true));

        assertThat(trip).isEqualTo(new ServedTrip("T1", DEPARTURE, ARRIVAL, true, 2, new FinalDelay(Duration.ofMinutes(4), true), null));
        assertThat(trip.affectedBy(Severity.HIGH))
                .isEqualTo(new ServedTrip("T1", DEPARTURE, ARRIVAL, true, 2, new FinalDelay(Duration.ofMinutes(4), true), Severity.HIGH));
    }

    static Stream<Executable> nullValues() {
        return Stream.of(
                () -> ServedTrip.of(null, DEPARTURE, ARRIVAL, false, 0, null),
                () -> ServedTrip.of("T1", null, ARRIVAL, false, 0, null),
                () -> ServedTrip.of("T1", DEPARTURE, null, false, 0, null));
    }

    @ParameterizedTest(name = "null value {index}")
    @MethodSource("nullValues")
    void shouldRejectNullValues(Executable creation) {
        assertThatThrownBy(creation::execute).isInstanceOf(NullPointerException.class);
    }

    static Stream<Executable> invalidValues() {
        return Stream.of(
                () -> ServedTrip.of(" ", DEPARTURE, ARRIVAL, false, 0, null),
                () -> ServedTrip.of("T1", ARRIVAL, DEPARTURE, false, 0, null),
                () -> ServedTrip.of("T1", DEPARTURE, ARRIVAL, false, -1, null));
    }

    @ParameterizedTest(name = "invalid value {index}")
    @MethodSource("invalidValues")
    void shouldRejectABlankIdAnArrivalBeforeTheDepartureAndNegativeStops(Executable creation) {
        assertThatThrownBy(creation::execute).isInstanceOf(IllegalArgumentException.class);
    }
}
