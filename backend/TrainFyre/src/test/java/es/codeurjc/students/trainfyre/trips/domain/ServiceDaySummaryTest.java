package es.codeurjc.students.trainfyre.trips.domain;

import es.codeurjc.students.trainfyre.trips.domain.event.DelaySource;
import es.codeurjc.students.trainfyre.trips.domain.event.FinalDelay;
import es.codeurjc.students.trainfyre.trips.domain.event.TripSummary;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ServiceDaySummaryTest {

    private static final Instant DEPARTURE = Instant.parse("2026-12-28T07:00:00Z");

    private static TripSummary trip(boolean cancelled, Integer minutesLate, boolean forecast) {
        return new TripSummary("T1", DEPARTURE, DEPARTURE.plusSeconds(3600), cancelled, 0,
                minutesLate == null ? null : new FinalDelay(Duration.ofMinutes(minutesLate), forecast ? DelaySource.FORECAST : DelaySource.MEASURED));
    }

    @Test
    void shouldCountTheTripsAndTakeTheMedianAndTheHighestDelayOfTheKnownOnes() {
        assertThat(ServiceDaySummary.of(List.of(
                        trip(false, 12, false), trip(false, -1, true), trip(false, 3, false), trip(false, null, false), trip(true, null, false))))
                .isEqualTo(new ServiceDaySummary(5, 2, 1, 1, Duration.ofMinutes(3), Duration.ofMinutes(12)));
    }

    @Test
    void shouldHaveNoDelaysWhenNoneIsKnown() {
        assertThat(ServiceDaySummary.of(List.of(trip(false, null, false)))).isEqualTo(new ServiceDaySummary(1, 0, 0, 0, null, null));
    }
}
