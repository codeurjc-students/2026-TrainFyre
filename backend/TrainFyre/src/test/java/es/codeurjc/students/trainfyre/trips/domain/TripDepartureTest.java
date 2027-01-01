package es.codeurjc.students.trainfyre.trips.domain;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;

import static es.codeurjc.students.trainfyre.trips.TripTestBuilder.aTrip;
import static es.codeurjc.students.trainfyre.trips.domain.DepartureStatus.CANCELLED;
import static es.codeurjc.students.trainfyre.trips.domain.DepartureStatus.EXPECTED;
import static es.codeurjc.students.trainfyre.trips.domain.DepartureStatus.SCHEDULED;
import static org.assertj.core.api.Assertions.assertThat;

/** A trip that arrives at the stops A to E every ten minutes from 07:00 and leaves each one a minute later. */
class TripDepartureTest {

    private Trip trip;

    @BeforeEach
    void setUp() {
        trip = tripBy("A", "B", "C", "D", "E");
    }

    private static Trip tripBy(String... stops) {
        Instant start = at("07:00:00");
        return aTrip("T1").withCalls(IntStream.range(0, stops.length).mapToObj(i -> {
            Instant arrival = start.plus(Duration.ofMinutes(10L * i));
            return new PlannedCall(stops[i], arrival, arrival.plusSeconds(60));
        }).toList()).build();
    }

    private static Instant at(String time) {
        return Instant.parse("2026-12-28T" + time + "Z");
    }

    private void seeAll(String... readings) {
        Arrays.stream(readings).map(reading -> reading.split(" "))
                .forEach(reading -> trip.apply(new Sighting(at(reading[0]), VehicleStatus.valueOf(reading[1]), reading[2], null, null)));
    }

    private void expect(String stop, String arrival) {
        trip.apply(new Forecast(List.of(new StopForecast(stop, at(arrival), false))));
    }

    private void assertDeparture(String stop, String now, DepartureStatus status, String expected) {
        assertThat(trip.nextDeparture(stop, at(now))).hasValueSatisfying(departure -> {
            assertThat(departure.status()).isEqualTo(status);
            assertThat(departure.expectedAt()).isEqualTo(at(expected));
        });
    }

    private void assertNoDeparture(String stop, String now) {
        assertThat(trip.nextDeparture(stop, at(now))).isEmpty();
    }

    @Test
    void shouldTellTheTripItsStopsAndWhichOneItLeaves() {
        assertThat(trip.nextDeparture("C", at("07:15:00"))).contains(new Departure(
                trip.getId(), List.of("A", "B", "C", "D", "E"), 2, at("07:21:00"), at("07:21:00"), SCHEDULED));
    }

    @Test
    void shouldLeaveAtItsHourWhenNobodyHasSeenIt() {
        assertDeparture("C", "07:21:00", SCHEDULED, "07:21:00");
        assertNoDeparture("C", "07:21:01");
    }

    @ParameterizedTest(name = "from {0}")
    @CsvSource({"B, 07:13:20", "C, 07:23:20", "D, 07:33:20"})
    void shouldLeaveTheStopsAheadAsLateAsItIsNow(String stop, String expected) {
        seeAll("07:12:00 ARRIVING B", "07:12:20 STOPPED B");

        assertDeparture(stop, "07:12:30", EXPECTED, expected);
    }

    @Test
    void shouldLeaveWhenTheProviderSaysRatherThanAsLateAsItIsNow() {
        seeAll("07:12:00 ARRIVING B", "07:12:20 STOPPED B");
        expect("C", "07:26:00");

        assertDeparture("C", "07:12:30", EXPECTED, "07:26:00");
    }

    @Test
    void shouldNotLeaveBeforeItsHourAlthoughItIsEarly() {
        seeAll("07:08:00 ARRIVING B", "07:08:20 STOPPED B");
        expect("C", "07:18:00");

        assertDeparture("B", "07:08:30", EXPECTED, "07:11:00");
        assertDeparture("C", "07:08:30", EXPECTED, "07:21:00");
    }

    @Test
    void shouldLeaveNowWhenItsHourHasGoneAndItIsStillSeenAtTheStop() {
        seeAll("07:10:00 ARRIVING B", "07:10:20 STOPPED B", "07:14:00 STOPPED B");

        assertDeparture("B", "07:14:10", EXPECTED, "07:14:10");
    }

    @Test
    void shouldKeepItsHourWhenItIsSeenButNobodyKnowsHowLateItIs() {
        seeAll("07:12:00 IN_TRANSIT C");

        assertDeparture("C", "07:12:10", SCHEDULED, "07:21:00");
        assertDeparture("D", "07:12:10", SCHEDULED, "07:31:00");
    }

    @Test
    void shouldLeaveNowOnlyTheStopWhereItIsWhenItsHourHasGoneAndNobodyKnowsHowLateItIs() {
        seeAll("07:31:20 IN_TRANSIT C");

        assertDeparture("C", "07:31:30", EXPECTED, "07:31:30");
        assertNoDeparture("D", "07:31:30");
    }

    @Test
    void shouldNotLeaveAgainTheStopsThatItHasLeft() {
        seeAll("07:10:00 ARRIVING B", "07:10:20 STOPPED B", "07:10:40 DEPARTED B");

        assertNoDeparture("A", "07:10:50");
        assertNoDeparture("B", "07:10:50");
    }

    @Test
    void shouldNotLeaveAgainAStopThatItHasLeftAlthoughNobodySawItThere() {
        seeAll("07:10:40 DEPARTED B");

        assertNoDeparture("B", "07:10:50");
    }

    @Test
    void shouldNotLeaveAgainAStopThatItWasSeenLeavingWhenTheLastReadingNamesNone() {
        seeAll("07:10:00 ARRIVING B", "07:10:20 STOPPED B", "07:10:40 DEPARTED B");
        trip.apply(new Sighting(at("07:10:55"), VehicleStatus.IN_TRANSIT, null, null, null));

        assertNoDeparture("B", "07:10:58");
    }

    @Test
    void shouldKeepItsHourWhenItHasNotBeenSeenForFiveMinutes() {
        seeAll("07:12:00 ARRIVING B", "07:12:20 STOPPED B");

        assertDeparture("C", "07:17:21", SCHEDULED, "07:21:00");
        assertNoDeparture("C", "07:21:01");
        assertNoDeparture("A", "07:00:30");
    }

    @Test
    void shouldBeCancelledUntilItsHour() {
        trip.apply(new Cancellation());

        assertDeparture("C", "07:21:00", CANCELLED, "07:21:00");
        assertNoDeparture("C", "07:21:01");
    }

    @Test
    void shouldNotLeaveItsLastStopNorTheOnesThatItSkipsNorTheOnesOfOtherTrips() {
        trip.apply(new Forecast(List.of(new StopForecast("B", at("07:10:00"), false), new StopForecast("C", null, true))));

        assertNoDeparture("E", "07:05:00");
        assertNoDeparture("C", "07:05:00");
        assertNoDeparture("Z", "07:05:00");
    }

    @Test
    void shouldLeaveTheStopOfACircularLineTheNextTimeThatItPassesByIt() {
        trip = tripBy("A", "B", "C", "A", "D");
        assertDeparture("A", "07:00:30", SCHEDULED, "07:01:00");
        assertDeparture("A", "07:01:30", SCHEDULED, "07:31:00");

        seeAll("07:10:00 ARRIVING B", "07:10:20 STOPPED B");
        assertDeparture("A", "07:10:30", EXPECTED, "07:31:20");
    }

    @ParameterizedTest(name = "at {0}: {1}")
    @CsvSource({"07:06:00, false", "07:06:01, true"})
    void shouldBeMissingWhenNobodyHasSeenItFiveMinutesAfterItShouldHaveLeft(String now, boolean missing) {
        assertThat(trip.isMissing(at(now))).isEqualTo(missing);
    }

    @Test
    void shouldNotBeMissingOnceItHasBeenSeen() {
        seeAll("07:00:00 STOPPED A");

        assertThat(trip.isMissing(at("07:30:00"))).isFalse();
    }
}
