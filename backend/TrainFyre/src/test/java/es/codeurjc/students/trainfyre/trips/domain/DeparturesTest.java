package es.codeurjc.students.trainfyre.trips.domain;

import es.codeurjc.students.trainfyre.common.domain.LineSource;
import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.trips.TripTestBuilder;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;

import static es.codeurjc.students.trainfyre.trips.TripTestBuilder.MONDAY;
import static es.codeurjc.students.trainfyre.trips.TripTestBuilder.aTrip;
import static es.codeurjc.students.trainfyre.trips.domain.DepartureStatus.CANCELLED;
import static es.codeurjc.students.trainfyre.trips.domain.DepartureStatus.SCHEDULED;
import static es.codeurjc.students.trainfyre.trips.domain.DepartureStatus.UNCONFIRMED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/** Trips that leave the stop A, where the departures are looked at, and end at another one an hour later. */
class DeparturesTest {

    private static final Instant NOW = Instant.parse("2026-12-28T07:00:00Z");

    private static TripTestBuilder aTripTo(String destination, int minutesFromNow, String id) {
        Instant start = NOW.plus(Duration.ofMinutes(minutesFromNow));
        Instant end = start.plus(Duration.ofHours(1));
        return aTrip(id).withCalls(List.of(new PlannedCall("Z", start, start), new PlannedCall("A", start.plusSeconds(600), start.plusSeconds(600)), new PlannedCall(destination, end, end)));
    }

    private static Trip cancelled(TripTestBuilder builder) {
        Trip trip = builder.build();
        trip.apply(new Cancellation());
        return trip;
    }

    private static Trip seen(TripTestBuilder builder) {
        Trip trip = builder.build();
        trip.apply(new Sighting(NOW.minusSeconds(3600), VehicleStatus.STOPPED, "Z", null, null));
        return trip;
    }

    private static List<String> idsOf(Trip... trips) {
        return Departures.next(Arrays.asList(trips), "A", NOW).stream().map(departure -> departure.trip().tripExternalId()).toList();
    }

    @Test
    void shouldGiveTheNextFourOfEachDestinationInOrder() {
        assertThat(idsOf(
                aTripTo("B", 50, "B5").build(), aTripTo("B", 40, "B4").build(), aTripTo("B", 30, "B3").build(), aTripTo("B", 20, "B2").build(),
                aTripTo("B", 10, "B1").build(), aTripTo("C", 55, "C1").build(), aTripTo("C", 5, "C0").build()))
                .containsExactly("C0", "B1", "B2", "B3", "B4", "C1");
    }

    @Test
    void shouldGiveAlsoTheCancelledOnesBetweenTheNextFour() {
        assertThat(idsOf(
                aTripTo("B", 10, "B1").build(), cancelled(aTripTo("B", 15, "X1")), aTripTo("B", 20, "B2").build(), aTripTo("B", 30, "B3").build(),
                aTripTo("B", 40, "B4").build(), cancelled(aTripTo("B", 45, "X2")), aTripTo("B", 50, "B5").build()))
                .containsExactly("B1", "X1", "B2", "B3", "B4");
    }

    @Test
    void shouldOrderByIdTheOnesOfTheSameHour() {
        assertThat(idsOf(aTripTo("C", 5, "T2").build(), aTripTo("B", 5, "T1").build())).containsExactly("T1", "T2");
    }

    @Test
    void shouldLeaveUnconfirmedTheMissingTripsOfALineWithTripsSeenThatDay() {
        Trip missing = aTripTo("B", -6, "missing").build();

        assertThat(Departures.next(List.of(missing, seen(aTripTo("B", -90, "seen")), aTripTo("B", 10, "later").build(), cancelled(aTripTo("B", -6, "cancelled"))), "A", NOW))
                .extracting(departure -> departure.trip().tripExternalId(), Departure::status)
                .containsExactly(
                        tuple("cancelled", CANCELLED),
                        tuple("missing", UNCONFIRMED),
                        tuple("later", SCHEDULED));
    }

    @Test
    void shouldTrustTheTimetableWhenNoTripOfTheLineHasBeenSeenThatDay() {
        LineDay theDayBefore = new LineDay(new LineSource(new DataSource("renfe", "10"), "C5"), MONDAY.minusDays(1));

        assertThat(Departures.next(List.of(aTripTo("B", -6, "missing").build(), seen(aTripTo("B", -90, "seen").on(theDayBefore))), "A", NOW))
                .extracting(Departure::status).containsExactly(SCHEDULED);
    }
}
