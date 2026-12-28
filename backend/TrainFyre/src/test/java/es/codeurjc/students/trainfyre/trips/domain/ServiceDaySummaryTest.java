package es.codeurjc.students.trainfyre.trips.domain;

import es.codeurjc.students.trainfyre.trips.domain.event.TripSummary;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ServiceDaySummaryTest {

    private static final Instant DEPARTURE = Instant.parse("2026-12-28T07:00:00Z");

    private static TripSummary trip(boolean cancelled, Integer minutesLate) {
        return new TripSummary("T1", DEPARTURE, DEPARTURE.plusSeconds(3600), cancelled, 0,
                minutesLate == null ? null : Duration.ofMinutes(minutesLate));
    }

    @Test
    void shouldCountTheTripsAndTakeTheMedianAndTheHighestDelayOfTheMeasuredOnes() {
        assertThat(ServiceDaySummary.of(List.of(trip(false, 12), trip(false, -1), trip(false, 3), trip(false, null), trip(true, null))))
                .isEqualTo(new ServiceDaySummary(5, 3, 1, Duration.ofMinutes(3), Duration.ofMinutes(12)));
    }

    @Test
    void shouldHaveNoDelaysWhenNothingWasMeasured() {
        assertThat(ServiceDaySummary.of(List.of(trip(false, null)))).isEqualTo(new ServiceDaySummary(1, 0, 0, null, null));
    }
}
