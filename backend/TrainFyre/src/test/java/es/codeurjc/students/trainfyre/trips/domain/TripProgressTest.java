package es.codeurjc.students.trainfyre.trips.domain;

import es.codeurjc.students.trainfyre.trips.domain.event.DelaySource;
import es.codeurjc.students.trainfyre.trips.domain.event.FinalDelay;
import es.codeurjc.students.trainfyre.trips.domain.event.TripSummary;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.trips.TripTestBuilder.aTrip;
import static es.codeurjc.students.trainfyre.trips.TripTestBuilder.callsFrom;
import static es.codeurjc.students.trainfyre.trips.domain.VehicleStatus.ARRIVING;
import static es.codeurjc.students.trainfyre.trips.domain.VehicleStatus.DEPARTED;
import static es.codeurjc.students.trainfyre.trips.domain.VehicleStatus.IN_TRANSIT;
import static es.codeurjc.students.trainfyre.trips.domain.VehicleStatus.STOPPED;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * A trip that leaves the stop A at 07:00 and stops at B, C, D, E and F every ten minutes. It arrives at each one on the hour and
 * leaves one minute later.
 */
class TripProgressTest {

    private Trip trip;

    @BeforeEach
    void setUp() {
        trip = tripBy("A", "B", "C", "D", "E", "F");
    }

    private static Trip tripBy(String... stops) {
        Instant start = at("07:00:00");
        return aTrip("T1").withCalls(IntStream.range(0, stops.length).mapToObj(i -> {
            Instant arrival = start.plus(Duration.ofMinutes(10L * i));
            boolean isEnd = i == 0 || i == stops.length - 1;
            return new PlannedCall(stops[i], arrival, isEnd ? arrival : arrival.plusSeconds(60));
        }).toList()).build();
    }

    private static Instant at(String time) {
        return time == null ? null : Instant.parse("2026-12-28T" + time + "Z");
    }

    private boolean see(String time, VehicleStatus status, String stop) {
        return see(time, status, stop, null);
    }

    private boolean see(String time, VehicleStatus status, String stop, GeoPoint place) {
        return trip.apply(new Sighting(at(time), status, stop, place, null));
    }

    /** Each reading has its time, its status and its stop and, if the place is known, a number that tells it from others. */
    private void seeAll(String... readings) {
        Arrays.stream(readings).map(reading -> reading.split(" ")).forEach(reading -> see(
                reading[0], VehicleStatus.valueOf(reading[1]), reading[2],
                reading.length > 3 ? new GeoPoint(40, Double.parseDouble(reading[3])) : null));
    }

    private boolean expect(StopForecast... stops) {
        return trip.apply(new Forecast(List.of(stops)));
    }

    private static StopForecast arrival(String stop, String time) {
        return new StopForecast(stop, at(time), false);
    }

    private static StopForecast skipped(String stop) {
        return new StopForecast(stop, null, true);
    }

    private boolean cancel() {
        return trip.apply(new Cancellation());
    }

    private Call call(int position) {
        return trip.getCalls().get(position);
    }

    private List<Integer> skippedCalls() {
        return IntStream.range(0, trip.getCalls().size()).filter(i -> call(i).skipped()).boxed().toList();
    }

    /** From A to B, where it arrives at 07:12:20 and that it leaves at 07:14:00. */
    private void goToB() {
        see("07:01:00", STOPPED, "A");
        see("07:01:20", IN_TRANSIT, "B");
        see("07:12:00", ARRIVING, "B");
        see("07:12:20", STOPPED, "B");
        see("07:14:00", STOPPED, "B");
        see("07:14:20", IN_TRANSIT, "C");
    }

    @Test
    void shouldArriveWithTheFirstReadingAtTheStopAndLeaveWithTheLastOne() {
        goToB();

        assertThat(call(1).arrivedAt()).isEqualTo(at("07:12:20"));
        assertThat(call(1).leftAt()).isEqualTo(at("07:14:00"));
        assertThat(call(2).isMeasured()).isFalse();
    }

    @Test
    void shouldOnlyMeasureTheDepartureAtTheFirstStopBecauseTheTrainUsuallyWaitsThere() {
        see("06:50:00", ARRIVING, "A");
        see("06:50:20", STOPPED, "A");
        see("07:01:00", STOPPED, "A");
        see("07:01:20", IN_TRANSIT, "B");

        assertThat(call(0).arrivedAt()).isNull();
        assertThat(call(0).leftAt()).isEqualTo(at("07:01:00"));
    }

    @Test
    void shouldNotMeasureTheDepartureFromTheLastStopBecauseTheTripIsOver() {
        see("07:51:00", STOPPED, "F");
        see("07:51:20", IN_TRANSIT, "F");

        assertThat(call(5).isMeasured()).isFalse();
    }

    @Test
    void shouldMeasureBothStopsWhenItGoesFromOneToTheNextBetweenTwoReadings() {
        see("07:10:00", STOPPED, "B");
        see("07:11:00", STOPPED, "C");

        assertThat(call(1).leftAt()).isEqualTo(at("07:10:00"));
        assertThat(call(2).arrivedAt()).isEqualTo(at("07:11:00"));
    }

    @Test
    void shouldNotInventTheHourOfAChangeThatWasNotSeen() {
        see("07:10:00", STOPPED, "B");
        see("07:11:01", IN_TRANSIT, "C");
        see("07:30:00", STOPPED, "C");

        assertThat(trip.getCalls()).noneMatch(Call::isMeasured);
    }

    @Test
    void shouldNotMeasureWhatHappensBetweenStopsThatAreNotConsecutive() {
        see("07:10:00", STOPPED, "B");
        see("07:10:20", STOPPED, "D");

        assertThat(trip.getCalls()).noneMatch(Call::isMeasured);
        assertThat(trip.getProgress().currentCall()).isEqualTo(3);
    }

    @Test
    void shouldTakeTheStopAfterASkippedOneAsTheNext() {
        expect(arrival("B", "07:10:00"), skipped("C"));
        see("07:10:00", STOPPED, "B");
        see("07:10:20", IN_TRANSIT, "D");

        assertThat(call(1).leftAt()).isEqualTo(at("07:10:00"));
    }

    @ParameterizedTest(name = "a reading at {0} of the stop {1}")
    @CsvSource({"07:14:20, C", "07:14:00, C"})
    void shouldIgnoreAReadingThatIsNotNew(String time, String stop) {
        goToB();
        List<Call> before = trip.getCalls();

        assertThat(see(time, STOPPED, stop)).isFalse();

        assertThat(trip.getCalls()).isEqualTo(before);
        assertThat(trip.getProgress().lastSighting().status()).isEqualTo(IN_TRANSIT);
    }

    @Test
    void shouldKeepWhereTheTrainIsAlthoughItsStopIsUnknownAndNotMeasureWithIt() {
        see("07:10:00", STOPPED, "B");
        assertThat(see("07:10:20", IN_TRANSIT, null)).isTrue();
        see("07:10:40", STOPPED, "C");

        assertThat(trip.getCalls()).noneMatch(Call::isMeasured);
        assertThat(trip.getProgress().currentCall()).isEqualTo(2);
    }

    @Test
    void shouldNotGoBackToAStopThatItHasLeft() {
        goToB();

        see("07:14:40", STOPPED, "A");

        assertThat(trip.getProgress().currentCall()).isEqualTo(2);
        assertThat(call(0).leftAt()).isEqualTo(at("07:01:00"));
    }

    @Test
    void shouldFollowTheStopsInOrderWhenALineEndsWhereItStarts() {
        trip = tripBy("A", "B", "A");

        see("07:00:00", STOPPED, "A");
        assertThat(trip.getProgress().currentCall()).isZero();

        see("07:00:20", IN_TRANSIT, "B");
        see("07:20:40", ARRIVING, "A");
        see("07:21:00", STOPPED, "A");

        assertThat(call(0).leftAt()).isEqualTo(at("07:00:00"));
        assertThat(call(2).arrivedAt()).isEqualTo(at("07:21:00"));
    }

    @Test
    void shouldKeepTheLastForecastOfEachStopAndTellWhetherItChanges() {
        assertThat(expect(arrival("B", "07:12:00"))).isTrue();
        assertThat(expect(arrival("B", "07:12:00"))).isFalse();
        assertThat(expect(arrival("B", "07:13:00"))).isTrue();

        assertThat(call(1).expectedAt()).isEqualTo(at("07:13:00"));
    }

    @Test
    void shouldIgnoreTheForecastOfAStopThatIsNotAheadOrThatTheTripDoesNotHave() {
        goToB();

        assertThat(expect(arrival("A", "07:20:00"), arrival("Z", "07:20:00"))).isFalse();

        see("07:21:00", ARRIVING, "C");
        see("07:21:20", STOPPED, "C");
        assertThat(expect(arrival("C", "07:22:00"))).isFalse();
    }

    @Test
    void shouldKeepSkippingAStopThatLeavesTheListBecauseTheTrainHasGonePastIt() {
        expect(arrival("B", "07:10:00"), skipped("C"), skipped("D"));
        assertThat(skippedCalls()).containsExactly(2, 3);

        expect(arrival("E", "07:35:00"));

        assertThat(skippedCalls()).containsExactly(2, 3);
    }

    @Test
    void shouldStopAgainWhereTheProviderDoesNotSkipAnyMore() {
        expect(arrival("B", "07:10:00"), skipped("C"), skipped("D"));

        expect(arrival("B", "07:10:00"), skipped("D"));

        assertThat(skippedCalls()).containsExactly(3);
    }

    @Test
    void shouldNotTakeAnEmptyForecastAsThatTheTrainStopsEverywhere() {
        expect(skipped("C"));

        assertThat(expect()).isFalse();

        assertThat(skippedCalls()).containsExactly(2);
    }

    @Test
    void shouldBelieveTheLastThingThatTheProviderSaysOfACancellation() {
        assertThat(cancel()).isTrue();
        assertThat(cancel()).isFalse();
        assertThat(trip.getProgress().cancelled()).isTrue();

        assertThat(expect()).isTrue();
        assertThat(trip.getProgress().cancelled()).isFalse();
    }

    @Test
    void shouldNotCancelATripThatHasLeft() {
        see("07:01:00", STOPPED, "A");
        see("07:01:20", IN_TRANSIT, "B");

        assertThat(cancel()).isFalse();

        assertThat(trip.getProgress().cancelled()).isFalse();
    }

    @Test
    void shouldStayCancelledWhileTheTrainWaitsAndRecoverWhenItLeaves() {
        cancel();
        see("07:01:00", STOPPED, "A");
        assertThat(trip.getProgress().cancelled()).isTrue();

        see("07:01:20", IN_TRANSIT, "B");

        assertThat(trip.getProgress().cancelled()).isFalse();
    }

    @Test
    void shouldCancelATripWhoseTrainIsParkedAtAnyStop() {
        see("07:21:00", STOPPED, "C");
        see("07:21:20", STOPPED, "C");

        assertThat(cancel()).isTrue();
    }

    @Test
    void shouldForgetWhatWasExpectedOfTheOldPlanButNotThatItIsCancelled() {
        expect(arrival("B", "07:12:00"));
        cancel();

        assertThat(trip.reschedule(null, callsFrom("2026-12-28T08:00:00Z"))).isTrue();

        assertThat(trip.getCalls()).isEqualTo(callsFrom("2026-12-28T08:00:00Z").stream().map(Call::of).toList());
        assertThat(trip.getProgress()).isEqualTo(Progress.NONE.withCancelled(true));
    }

    @Test
    void shouldKeepWhatIsKnownWhenOnlyTheHeadsignChanges() {
        expect(arrival("B", "07:12:00"));

        assertThat(trip.reschedule("Atocha", trip.plannedCalls())).isTrue();

        assertThat(call(1).expectedAt()).isEqualTo(at("07:12:00"));
    }

    @Test
    void shouldNotChangeThePlanOfATripThatHasLeft() {
        goToB();

        assertThat(trip.reschedule("Atocha", callsFrom("2026-12-28T08:00:00Z"))).isFalse();

        assertThat(trip.departure()).isEqualTo(at("07:00:00"));
        assertThat(call(1).isMeasured()).isTrue();
    }

    @Test
    void shouldTakeTheDelayOfNowFromWhatIsExpectedAtTheNextStop() {
        goToB();
        expect(arrival("C", "07:25:00"));

        assertThat(trip.liveDelay(at("07:15:00")))
                .contains(new LiveDelay(Duration.ofMinutes(5), DelaySource.FORECAST, at("07:14:20")));
    }

    @Test
    void shouldTakeTheDelayOfNowFromTheLastMeasuredHourWhenNothingIsExpected() {
        goToB();

        assertThat(trip.liveDelay(at("07:15:00")))
                .contains(new LiveDelay(Duration.ofMinutes(3), DelaySource.MEASURED, at("07:14:20")));
    }

    @Test
    void shouldUseTheArrivalWhileTheTrainIsStillAtTheStop() {
        see("07:12:00", ARRIVING, "B");
        see("07:12:20", STOPPED, "B");
        expect(arrival("B", "07:15:00"));

        assertThat(trip.liveDelay(at("07:12:30")).orElseThrow().delay()).isEqualTo(Duration.ofSeconds(140));
    }

    @Test
    void shouldBeAtLeastAsLateAsTheHourInWhichTheTrainHadNotArrivedYet() {
        expect(arrival("C", "07:21:00"));
        see("07:26:00", IN_TRANSIT, "C");

        assertThat(trip.liveDelay(at("07:26:10")).orElseThrow().delay()).isEqualTo(Duration.ofMinutes(6));
    }

    @Test
    void shouldNotBelieveAForecastThatTheProviderHasForgotten() {
        expect(arrival("C", "07:21:00"));
        see("07:26:01", IN_TRANSIT, "C");

        assertThat(trip.liveDelay(at("07:26:10"))).isEmpty();
    }

    @Test
    void shouldNotCallEarlyATrainThatArrivesAtItsFirstStopBeforeItsHour() {
        see("06:45:00", ARRIVING, "A");
        expect(arrival("A", "06:46:00"));

        assertThat(trip.liveDelay(at("06:45:10"))).isEmpty();
    }

    @ParameterizedTest(name = "at {0} it is still known: {1}")
    @CsvSource({"07:19:20, true", "07:19:21, false"})
    void shouldNotKnowTheDelayOfATrainThatHasNotBeenSeenForFiveMinutes(String now, boolean known) {
        goToB();

        assertThat(trip.liveDelay(at(now)).isPresent()).isEqualTo(known);
    }

    @Test
    void shouldNotHaveADelayWhenItHasNotBeenSeenOrItIsCancelled() {
        expect(arrival("B", "07:12:00"));
        assertThat(trip.liveDelay(at("07:00:00"))).isEmpty();

        see("07:00:00", STOPPED, "A");
        cancel();
        assertThat(trip.liveDelay(at("07:00:00"))).isEmpty();
    }

    static Stream<Arguments> trainsOnTheirWay() {
        return Stream.of(
                Arguments.of("going from one stop to another", "07:01:30", new String[]{"07:01:00 STOPPED A", "07:01:20 IN_TRANSIT B"}),
                Arguments.of("stopped at a stop in the middle", "07:12:30", new String[]{"07:12:00 ARRIVING B", "07:12:20 STOPPED B"}),
                Arguments.of("arriving at its last stop", "07:55:10", new String[]{"07:44:00 STOPPED E", "07:55:00 ARRIVING F"}),
                Arguments.of("still at its first stop when it should leave", "07:00:00", new String[]{"06:59:50 STOPPED A"}),
                Arguments.of("already gone before its hour", "06:58:30", new String[]{"06:58:00 STOPPED A", "06:58:20 IN_TRANSIT B"}),
                Arguments.of("seen five minutes ago", "07:06:20", new String[]{"07:01:00 STOPPED A", "07:01:20 IN_TRANSIT B"}));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("trainsOnTheirWay")
    void shouldBeRunningWhenItsTrainIsOnItsWay(String scenario, String now, String[] readings) {
        seeAll(readings);

        assertThat(trip.isRunning(at(now))).isTrue();
    }

    static Stream<Arguments> trainsThatAreNotOnTheirWay() {
        return Stream.of(
                Arguments.of("never seen", "07:15:00", new String[]{}),
                Arguments.of("seen more than five minutes ago", "07:06:21", new String[]{"07:01:00 STOPPED A", "07:01:20 IN_TRANSIT B"}),
                Arguments.of("waiting for its hour at its first stop", "06:59:59", new String[]{"06:59:50 STOPPED A"}),
                Arguments.of("stopped at its last stop", "07:55:30", new String[]{"07:55:00 ARRIVING F", "07:55:20 STOPPED F"}));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("trainsThatAreNotOnTheirWay")
    void shouldNotBeRunningWhenItsTrainIsNotOnItsWay(String scenario, String now, String[] readings) {
        seeAll(readings);

        assertThat(trip.isRunning(at(now))).isFalse();
    }

    @Test
    void shouldNotBeRunningWhenItIsCancelledAlthoughItsTrainIsSeen() {
        see("07:01:00", STOPPED, "A");
        cancel();

        assertThat(trip.isRunning(at("07:01:10"))).isFalse();
    }

    @Test
    void shouldBeRunningAtTheStartOfALineThatEndsWhereItStarts() {
        trip = tripBy("A", "B", "A");

        see("07:01:00", STOPPED, "A");

        assertThat(trip.isRunning(at("07:01:10"))).isTrue();
    }

    static Stream<Arguments> stopsOfTheLastReading() {
        return Stream.of(
                Arguments.of("never seen", null, new String[]{}),
                Arguments.of("where it is stopped", 1, new String[]{"07:12:20 STOPPED B"}),
                Arguments.of("the one that it goes to", 2, new String[]{"07:12:20 STOPPED B", "07:14:20 IN_TRANSIT C"}),
                Arguments.of("the one that it goes to, whose departure nobody saw", 1, new String[]{"07:12:20 IN_TRANSIT B"}),
                Arguments.of("the next one, because it has already left the one of the reading", 2, new String[]{"07:12:20 STOPPED B", "07:12:40 DEPARTED B"}),
                Arguments.of("the next one, although nobody saw it at the one that it has left", 2, new String[]{"07:12:40 DEPARTED B"}),
                Arguments.of("where it is stopped again", 1, new String[]{"07:12:20 STOPPED B", "07:12:40 DEPARTED B", "07:13:00 STOPPED B"}),
                Arguments.of("one that is not of the trip", null, new String[]{"07:12:20 STOPPED B", "07:14:20 IN_TRANSIT Z"}));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("stopsOfTheLastReading")
    void shouldTellTheStopOfItsTrainOnlyWhenTheLastReadingNamesOneOfTheTrip(String scenario, Integer position, String[] readings) {
        seeAll(readings);

        assertThat(trip.currentStop()).isEqualTo(Optional.ofNullable(position));
    }

    @Test
    void shouldGoToTheNextStopThatItDoesNotSkipWhenItHasLeftTheOneOfItsReading() {
        see("07:12:20", STOPPED, "B");
        expect(arrival("D", "07:31:00"), skipped("C"));
        see("07:12:40", DEPARTED, "B");

        assertThat(trip.currentStop()).contains(3);
    }

    @Test
    void shouldBeAsLateAsItIsExpectedAtTheNextStopWhenItHasLeftTheOneOfItsReading() {
        expect(arrival("B", "07:12:00"), arrival("C", "07:25:00"));

        see("07:12:40", DEPARTED, "B");

        assertThat(trip.liveDelay(at("07:12:50")).orElseThrow().delay())
                .isEqualTo(Duration.between(call(2).planned().arrival(), at("07:25:00")));
    }

    @Test
    void shouldTellWhichOfTheTwoTimesThatACircularLinePassesByAStop() {
        trip = tripBy("A", "B", "A");

        seeAll("07:12:20 STOPPED B", "07:14:20 IN_TRANSIT A");

        assertThat(trip.currentStop()).contains(2);
    }

    @Test
    void shouldNotKnowTheStopOfItsTrainWhenTheProviderDoesNotSayIt() {
        see("07:12:20", STOPPED, "B");
        see("07:14:20", IN_TRANSIT, null);

        assertThat(trip.currentStop()).isEmpty();
    }

    /** Two of the six stops are the last 20%. */
    static Stream<Arguments> endsOfATrip() {
        return Stream.of(
                Arguments.of("the arrival at the last stop", new String[]{"07:54:40 IN_TRANSIT E", "07:55:00 ARRIVING F", "07:55:20 STOPPED F"}, 320),
                Arguments.of("the arrival at the previous one, also if it leaves later",
                        new String[]{"07:41:00 ARRIVING E", "07:41:20 STOPPED E", "07:44:00 STOPPED E", "07:44:20 IN_TRANSIT F"}, 80),
                Arguments.of("the departure when nobody saw the arrival", new String[]{"07:44:00 STOPPED E", "07:44:20 IN_TRANSIT F"}, 180),
                Arguments.of("nothing measured only before", new String[]{"07:31:00 ARRIVING D", "07:31:20 STOPPED D"}, null),
                Arguments.of("an early one", new String[]{"07:47:40 IN_TRANSIT E", "07:48:00 ARRIVING F", "07:49:00 STOPPED F"}, -60));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("endsOfATrip")
    void shouldTakeTheFinalDelayFromTheLastStopMeasuredAtTheEndOfTheTrip(String scenario, String[] readings, Integer seconds) {
        seeAll(readings);

        assertThat(trip.finalDelay().orElse(null)).isEqualTo(seconds == null ? null : measured(seconds));
    }

    private static FinalDelay measured(int seconds) {
        return new FinalDelay(Duration.ofSeconds(seconds), DelaySource.MEASURED);
    }

    /** It leaves E, where it arrived 80 seconds late, and it has not arrived at F yet. */
    private void goToF(String lastSeen) {
        see("07:41:00", ARRIVING, "E");
        see("07:41:20", STOPPED, "E");
        see(lastSeen, IN_TRANSIT, "F");
    }

    @Test
    void shouldTakeTheFinalDelayFromTheLastForecastWhenNobodySawTheArrivalAtTheLastStop() {
        expect(arrival("F", "07:52:00"));
        goToF("07:49:00");
        expect(arrival("F", "07:54:00"));

        assertThat(trip.finalDelay()).contains(new FinalDelay(Duration.ofMinutes(4), DelaySource.FORECAST));
    }

    @Test
    void shouldTakeTheFinalDelayFromTheArrivalAtTheLastStopWhateverWasExpected() {
        expect(arrival("F", "07:54:00"));
        see("07:54:40", IN_TRANSIT, "E");
        see("07:55:00", ARRIVING, "F");
        see("07:55:20", STOPPED, "F");

        assertThat(trip.finalDelay()).contains(measured(320));
    }

    @Test
    void shouldNotTakeTheFinalDelayFromTheForecastOfATrainThatWasNotSeenAtTheEndOfTheTrip() {
        see("07:30:00", ARRIVING, "D");
        expect(arrival("F", "07:54:00"));

        assertThat(trip.finalDelay()).isEmpty();
    }

    @Test
    void shouldTakeTheFinalDelayFromTheForecastOfATrainThatWasOnlySeenGoingAtTheEndOfTheTrip() {
        see("07:43:00", STOPPED, "E");
        see("07:43:20", ARRIVING, "F");
        expect(arrival("F", "07:54:00"));

        assertThat(trip.finalDelay()).contains(new FinalDelay(Duration.ofMinutes(4), DelaySource.FORECAST));
    }

    @Test
    void shouldTakeTheFinalDelayFromTheLastForecastHoweverLateItIs() {
        goToF("08:49:00");
        expect(arrival("F", "08:55:00"));

        assertThat(trip.finalDelay()).contains(new FinalDelay(Duration.ofMinutes(65), DelaySource.FORECAST));
    }

    @Test
    void shouldNotTakeTheFinalDelayFromAForecastThatWasForgotten() {
        expect(arrival("F", "07:54:00"));

        goToF("07:59:00");
        assertThat(trip.finalDelay()).contains(new FinalDelay(Duration.ofMinutes(4), DelaySource.FORECAST));

        see("07:59:01", IN_TRANSIT, "F");
        assertThat(trip.finalDelay()).contains(measured(80));
    }

    static Stream<Arguments> arrivalsAtTheEnd() {
        return Stream.of(
                Arguments.of("it does not move, although it is said to be arriving", new String[]{
                        "07:54:40 IN_TRANSIT E 1", "07:55:00 ARRIVING F 2", "07:55:20 ARRIVING F 2", "07:55:40 ARRIVING F 2"}, 300),
                Arguments.of("it does not move and then it is said to be stopped", new String[]{
                        "07:54:40 IN_TRANSIT E 1", "07:55:00 ARRIVING F 2", "07:55:20 STOPPED F 2"}, 300),
                Arguments.of("it was held on its way to it", new String[]{
                        "07:49:00 IN_TRANSIT F 1", "07:49:20 IN_TRANSIT F 1", "07:59:40 IN_TRANSIT F 1", "08:00:00 ARRIVING F 2",
                        "08:00:20 ARRIVING F 2"}, 600),
                Arguments.of("it was held while it was said to be arriving", new String[]{
                        "07:48:40 IN_TRANSIT E 1", "07:49:00 ARRIVING F 2", "07:49:20 ARRIVING F 2", "07:59:20 ARRIVING F 2",
                        "07:59:40 ARRIVING F 3", "08:00:00 ARRIVING F 4", "08:00:20 ARRIVING F 4"}, 600),
                Arguments.of("it is placed elsewhere for an instant while it is stopped", new String[]{
                        "07:54:40 IN_TRANSIT E 1", "07:55:00 STOPPED F 2", "07:55:20 STOPPED F 9", "07:55:40 STOPPED F 2"}, 300));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("arrivalsAtTheEnd")
    void shouldArriveAtTheLastStopWhenItComesToThePlaceWhereItStays(String scenario, String[] readings, int seconds) {
        see("07:31:00", STOPPED, "D");
        seeAll(readings);
        expect(arrival("F", "08:30:00"));

        assertThat(trip.finalDelay()).contains(measured(seconds));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', textBlock = """
            it was there the first time that it was seen | 07:55:00 ARRIVING F 2, 07:55:20 ARRIVING F 2
            it was there and it is placed elsewhere      | 07:55:00 ARRIVING F 2, 07:55:20 ARRIVING F 9, 07:55:40 ARRIVING F 2, 07:56:00 ARRIVING F 2
            it was there and its place is not said       | 07:55:00 ARRIVING F 2, 07:55:20 ARRIVING F, 07:55:40 ARRIVING F 2, 07:56:00 ARRIVING F 2
            it was always at the same stop               | 07:43:00 ARRIVING E 1, 07:43:20 ARRIVING E 1
            it is lost after five minutes without moving | 07:31:00 STOPPED D 0, 07:50:00 IN_TRANSIT E 2, 07:55:00 IN_TRANSIT E 2
            it left a stop and has not moved since then  | 07:31:00 STOPPED D 0, 07:50:00 DEPARTED E 2, 07:55:00 DEPARTED E 2
            """)
    void shouldNotKnowTheFinalDelayWhenNobodySawHowItEnded(String scenario, String readings) {
        expect(arrival("F", "07:56:00"));
        seeAll(readings.split(", "));
        expect(arrival("F", "07:57:00"));

        assertThat(trip.finalDelay()).isEmpty();
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', textBlock = """
            it is lost while it moves                         | 07:49:40 IN_TRANSIT E 1, 07:50:00 IN_TRANSIT E 2
            it is lost after less than five without moving    | 07:49:40 IN_TRANSIT E 1, 07:50:00 IN_TRANSIT E 2, 07:54:59 IN_TRANSIT E 2
            it is lost as soon as it is placed at the last    | 07:54:40 IN_TRANSIT E 1, 07:55:00 ARRIVING F 2
            """)
    void shouldTakeTheFinalDelayFromTheLastForecastWhenItIsLostOnItsWay(String scenario, String readings) {
        see("07:31:00", STOPPED, "D");
        seeAll(readings.split(", "));
        expect(arrival("F", "07:56:00"));

        assertThat(trip.finalDelay()).contains(new FinalDelay(Duration.ofMinutes(6), DelaySource.FORECAST));
    }

    /** The provider goes on expecting a train that is already there, so what it says then is not taken. */
    @Test
    void shouldTakeTheFinalDelayFromTheForecastBeforeItWasSeenAgainAlreadyAtTheLastStop() {
        seeAll("07:49:00 IN_TRANSIT E 1");
        expect(arrival("F", "07:54:00"));
        seeAll("07:55:00 ARRIVING F 2", "07:55:20 ARRIVING F 2");
        expect(arrival("F", "08:20:00"));
        seeAll("08:20:00 ARRIVING F 2");

        assertThat(trip.finalDelay()).contains(new FinalDelay(Duration.ofMinutes(4), DelaySource.FORECAST));
    }

    @Test
    void shouldNotBeRunningOnceItStaysAtItsLastStopAlthoughItIsSaidToBeArriving() {
        seeAll("07:54:40 IN_TRANSIT E 1", "07:55:00 ARRIVING F 2");
        assertThat(trip.isRunning(at("07:55:10"))).isTrue();

        seeAll("07:55:20 ARRIVING F 2");
        assertThat(trip.isRunning(at("07:55:30"))).isFalse();
    }

    @Test
    void shouldNotTakeTheFinalDelayFromTheForecastOfAStopWhereItDoesNotStop() {
        expect(arrival("F", "07:54:00"), skipped("F"));
        goToF("07:49:00");
        assertThat(trip.finalDelay()).contains(measured(80));
    }

    @Test
    void shouldNotHaveAFinalDelayWhenItIsCancelled() {
        expect(arrival("F", "07:54:00"));
        cancel();

        assertThat(trip.finalDelay()).isEmpty();
    }

    @Test
    void shouldLookAtTheLastStopOfATripThatHasFew() {
        trip = tripBy("A", "B");
        see("07:00:00", STOPPED, "A");
        see("07:00:20", IN_TRANSIT, "B");
        assertThat(trip.finalDelay()).isEmpty();

        see("07:11:40", IN_TRANSIT, "B");
        see("07:12:00", STOPPED, "B");
        assertThat(trip.finalDelay()).contains(measured(120));
    }

    @Test
    void shouldSummariseHowItWent() {
        expect(arrival("B", "07:10:00"), skipped("C"));
        see("07:54:40", IN_TRANSIT, "E");
        see("07:55:00", ARRIVING, "F");
        see("07:55:20", STOPPED, "F");

        assertThat(trip.summary()).isEqualTo(new TripSummary(
                "T1", at("07:00:00"), at("07:50:00"), false, 1, measured(320)));
    }

    @Test
    void shouldSummariseThatNobodySawTheArrival() {
        goToF("07:49:00");
        expect(arrival("F", "07:54:00"));

        assertThat(trip.summary()).isEqualTo(new TripSummary(
                "T1", at("07:00:00"), at("07:50:00"), false, 0, new FinalDelay(Duration.ofMinutes(4), DelaySource.FORECAST)));
    }

    @Test
    void shouldSummariseACancelledTripWithoutADelay() {
        cancel();

        assertThat(trip.summary().cancelled()).isTrue();
        assertThat(trip.summary().finalDelay()).isNull();
    }

    @Test
    void shouldNotTakeAsADepartureThatAStoppedTrainIsSaidToBeArrivingAgain() {
        see("06:45:00", STOPPED, "A");
        see("06:45:20", ARRIVING, "A");
        assertThat(call(0).isMeasured()).isFalse();

        see("07:01:00", STOPPED, "A");
        see("07:01:20", DEPARTED, "A");
        see("07:02:40", ARRIVING, "B");

        assertThat(call(0).leftAt()).isEqualTo(at("07:01:00"));
    }

    @Test
    void shouldTakeBackADepartureWhenTheTrainIsStillAtTheStop() {
        see("07:14:00", STOPPED, "B");
        see("07:14:20", DEPARTED, "B");
        assertThat(call(1).leftAt()).isEqualTo(at("07:14:00"));

        see("07:18:00", STOPPED, "B");

        assertThat(call(1).isMeasured()).isFalse();
    }

    @Test
    void shouldNotMeasureLaterTheArrivalOfATrainThatWasAlreadyAtTheStop() {
        see("07:49:00", IN_TRANSIT, "F");
        see("07:55:00", STOPPED, "F");
        see("07:55:20", ARRIVING, "F");
        see("07:55:40", STOPPED, "F");

        assertThat(call(5).isMeasured()).isFalse();
        assertThat(trip.finalDelay()).isEmpty();
    }

    @Test
    void shouldStayCancelledWhenTheStatusOfAParkedTrainFlickers() {
        see("07:21:00", STOPPED, "C");
        cancel();

        see("07:21:20", ARRIVING, "C");
        see("07:21:40", STOPPED, "C");

        assertThat(trip.getProgress().cancelled()).isTrue();
    }

    @Test
    void shouldNotCancelATripThatAdvancedWhileNobodySawIt() {
        see("07:09:00", IN_TRANSIT, "B");
        see("07:29:00", IN_TRANSIT, "D");

        assertThat(cancel()).isFalse();
    }

    @Test
    void shouldUseTheLastStopThatTheProviderExpectsWhenItDoesNotKnowWhereTheTrainIs() {
        expect(arrival("B", "07:10:00"));
        see("07:10:00", STOPPED, "B");
        expect(arrival("C", "07:22:00"));
        see("07:14:00", IN_TRANSIT, null);

        assertThat(trip.liveDelay(at("07:14:10")).orElseThrow().delay()).isEqualTo(Duration.ofMinutes(2));
    }

    @Test
    void shouldNotShowTheDelayOfTheLastStopWhenTheTrainIsHeldLongerThanItWasExpected() {
        goToB();
        expect(arrival("C", "07:24:00"));

        see("07:29:01", STOPPED, "C");
        see("07:29:20", STOPPED, "C");
        expect(arrival("D", "07:31:00"));
        see("07:36:01", STOPPED, "C");

        assertThat(trip.liveDelay(at("07:36:10"))).isEmpty();
    }

    @Test
    void shouldKeepTheHourExpectedWhenTheProviderNamesTheStopWithoutOne() {
        expect(arrival("C", "07:25:00"));

        assertThat(expect(new StopForecast("C", null, false))).isFalse();

        assertThat(call(2).expectedAt()).isEqualTo(at("07:25:00"));
    }

    @Test
    void shouldGoBackToItsStopWhenAReadingNamedOneFurtherOn() {
        goToB();
        see("07:14:40", ARRIVING, "F");

        see("07:15:00", IN_TRANSIT, "C");
        see("07:21:00", ARRIVING, "C");
        see("07:21:20", STOPPED, "C");

        assertThat(trip.getProgress().currentCall()).isEqualTo(2);
        assertThat(call(2).arrivedAt()).isEqualTo(at("07:21:20"));
        assertThat(call(5).isMeasured()).isFalse();
    }

    @Test
    void shouldTakeBackTheDepartureWhenTheTrainIsSeenAgainAtTheStopThatItSeemedToLeave() {
        see("07:12:00", ARRIVING, "B");
        see("07:12:20", STOPPED, "B");
        see("07:12:40", ARRIVING, "C");
        see("07:13:00", STOPPED, "B");
        see("07:14:00", STOPPED, "B");
        see("07:14:20", IN_TRANSIT, "C");

        assertThat(call(1).arrivedAt()).isEqualTo(at("07:12:20"));
        assertThat(call(1).leftAt()).isEqualTo(at("07:14:00"));
    }

    @Test
    void shouldNotMeasureAnythingWhenItGoesBack() {
        see("07:21:00", STOPPED, "C");
        see("07:21:20", STOPPED, "B");

        assertThat(trip.getCalls()).noneMatch(Call::isMeasured);
    }

    @Test
    void shouldNotHaveLeftWhenItIsSeenAgainAtItsFirstStop() {
        see("06:20:00", STOPPED, "A");
        see("06:20:20", ARRIVING, "B");
        see("06:20:40", STOPPED, "A");

        assertThat(trip.hasLeft()).isFalse();
        assertThat(call(0).isMeasured()).isFalse();
        assertThat(cancel()).isTrue();
    }
}
