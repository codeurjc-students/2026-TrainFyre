package es.codeurjc.students.trainfyre.trips.domain.event;

import es.codeurjc.students.trainfyre.common.domain.LineSource;
import es.codeurjc.students.trainfyre.common.domain.DataSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LineServiceDaySynchronizedTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 28);
    private static final Instant DEPARTURE = Instant.parse("2026-12-28T07:10:00Z");
    private static final Instant ARRIVAL = DEPARTURE.plusSeconds(3000);
    private static final TripSummary TRIP = new TripSummary("T1", DEPARTURE, ARRIVAL, false, 0, null);

    @Test
    void shouldCopyTheTrips() {
        List<TripSummary> trips = new ArrayList<>(List.of(TRIP));

        LineServiceDaySynchronized event = new LineServiceDaySynchronized(new LineSource(new DataSource("renfe", "10"), "C5"), DAY, trips);
        trips.clear();

        assertThat(event.trips()).containsExactly(TRIP);
    }

    static Stream<Executable> nullValues() {
        return Stream.of(
                () -> new LineServiceDaySynchronized(null, DAY, List.of()),
                () -> new LineServiceDaySynchronized(new LineSource(new DataSource("renfe", "10"), "C5"), null, List.of()),
                () -> new LineServiceDaySynchronized(new LineSource(new DataSource("renfe", "10"), "C5"), DAY, null),
                () -> new TripSummary(null, DEPARTURE, ARRIVAL, false, 0, null),
                () -> new TripSummary("T1", null, ARRIVAL, false, 0, null),
                () -> new TripSummary("T1", DEPARTURE, null, false, 0, null));
    }

    @ParameterizedTest(name = "null value {index}")
    @MethodSource("nullValues")
    void shouldRejectNullValues(Executable creation) {
        assertThatThrownBy(creation::execute).isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldRejectANegativeNumberOfSkippedStops() {
        assertThatThrownBy(() -> new TripSummary("T1", DEPARTURE, ARRIVAL, false, -1, null)).isInstanceOf(IllegalArgumentException.class);
    }
}
