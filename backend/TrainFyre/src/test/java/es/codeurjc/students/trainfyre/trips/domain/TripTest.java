package es.codeurjc.students.trainfyre.trips.domain;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.trips.TripTestBuilder.C5_ON_MONDAY;
import static es.codeurjc.students.trainfyre.trips.TripTestBuilder.MONDAY;
import static es.codeurjc.students.trainfyre.trips.TripTestBuilder.aTrip;
import static es.codeurjc.students.trainfyre.trips.TripTestBuilder.callsFrom;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TripTest {

    private static final List<PlannedCall> CALLS = callsFrom("2026-12-28T07:10:00Z");
    private static final List<PlannedCall> LATER_CALLS = callsFrom("2026-12-28T07:30:00Z");

    @Test
    void shouldBeIdentifiedInsideItsMapByItsExternalIdAndServiceDay() {
        Trip trip = Trip.plan(C5_ON_MONDAY, "T1", "Humanes", CALLS, true);

        assertThat(trip.getId()).isEqualTo(new TripId(new DataSource("renfe", "10"), "T1", MONDAY));
        assertThat(trip.getLineExternalId()).isEqualTo("C5");
        assertThat(trip.getHeadsign()).isEqualTo("Humanes");
        assertThat(trip.plannedCalls()).isEqualTo(CALLS);
        assertThat(trip.getVersion()).isNull();
    }

    @Test
    void shouldGoFromTheDepartureOfItsFirstStopToTheArrivalAtTheLastOne() {
        Trip trip = aTrip("T1").withCalls(List.of(
                new PlannedCall("A", Instant.parse("2026-12-28T07:00:00Z"), Instant.parse("2026-12-28T07:10:00Z")),
                new PlannedCall("B", Instant.parse("2026-12-28T08:00:00Z"), Instant.parse("2026-12-28T08:05:00Z")))).build();

        assertThat(trip.departure()).isEqualTo(Instant.parse("2026-12-28T07:10:00Z"));
        assertThat(trip.arrival()).isEqualTo(Instant.parse("2026-12-28T08:00:00Z"));
    }

    @ParameterizedTest(name = "at {0} it still has to leave: {1}")
    @CsvSource({"2026-12-28T07:09:59Z, true", "2026-12-28T07:10:00Z, false", "2026-12-28T07:10:01Z, false"})
    void shouldLeaveAfterAnInstantWhenItsPlannedDepartureIsLater(Instant instant, boolean leavesLater) {
        assertThat(aTrip("T1").withCalls(CALLS).build().leavesAfter(instant)).isEqualTo(leavesLater);
    }

    static Stream<Arguments> newPlans() {
        return Stream.of(
                Arguments.of("other hours", "Humanes", LATER_CALLS, true),
                Arguments.of("other headsign", "Móstoles", CALLS, true),
                Arguments.of("no headsign any more", null, CALLS, true),
                Arguments.of("the same plan", "Humanes", CALLS, false));
    }

    @ParameterizedTest(name = "{0}: changes {3}")
    @MethodSource("newPlans")
    void shouldTakeTheNewPlanAndTellWhetherItChanges(String scenario, String headsign, List<PlannedCall> calls, boolean changes) {
        Trip trip = aTrip("T1").withHeadsign("Humanes").withCalls(CALLS).build();

        assertThat(trip.reschedule(headsign, calls)).isEqualTo(changes);

        assertThat(trip.getHeadsign()).isEqualTo(headsign);
        assertThat(trip.plannedCalls()).isEqualTo(calls);
    }

    static Stream<Arguments> invalidCalls() {
        return Stream.of(
                Arguments.of("no stops", List.of()),
                Arguments.of("only one stop", CALLS.subList(0, 1)),
                Arguments.of("stops in the wrong order", CALLS.reversed()));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidCalls")
    void shouldRejectStopsThatAreNotATrip(String scenario, List<PlannedCall> calls) {
        Trip trip = aTrip("T1").build();

        assertThatThrownBy(() -> trip.reschedule(null, calls)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Trip.plan(C5_ON_MONDAY, "T1", null, calls, true)).isInstanceOf(IllegalArgumentException.class);
    }

    static Stream<Executable> nullValues() {
        return Stream.of(
                () -> Trip.plan(null, "T1", null, CALLS, true),
                () -> Trip.plan(C5_ON_MONDAY, null, null, CALLS, true),
                () -> Trip.plan(C5_ON_MONDAY, "T1", null, null, true),
                () -> Trip.reconstitute(new TripId(new DataSource("renfe", "10"), "T1", MONDAY), null, "C5", null, CALLS.stream().map(Call::of).toList(), Progress.NONE, true),
                () -> Trip.reconstitute(new TripId(new DataSource("renfe", "10"), "T1", MONDAY), 3L, "C5", null, CALLS.stream().map(Call::of).toList(), null, true));
    }

    @ParameterizedTest(name = "null value {index}")
    @MethodSource("nullValues")
    void shouldRejectNullValues(Executable creation) {
        assertThatThrownBy(creation::execute).isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldKeepItsVersionWhenItIsRebuiltFromItsStoredState() {
        Trip trip = Trip.reconstitute(new TripId(new DataSource("renfe", "10"), "T1", MONDAY), 3L, "C5", null, CALLS.stream().map(Call::of).toList(), Progress.NONE, true);

        assertThat(trip.getVersion()).isEqualTo(3L);
        assertThat(trip.getLineExternalId()).isEqualTo("C5");
    }

    @Test
    void shouldRejectABlankExternalId() {
        assertThatThrownBy(() -> Trip.plan(C5_ON_MONDAY, " ", null, CALLS, true)).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest(name = "at {0} it is {1} minutes away")
    @CsvSource({"2026-12-28T07:10:00Z, 0", "2026-12-28T07:40:00Z, 0", "2026-12-28T08:00:00Z, 0", "2026-12-28T06:50:00Z, 20", "2026-12-29T08:00:00Z, 1440"})
    void shouldTellHowFarAnInstantIsFromItsPlan(Instant instant, long minutes) {
        assertThat(aTrip("T1").withCalls(CALLS).build().timeTo(instant)).isEqualTo(Duration.ofMinutes(minutes));
    }
}
