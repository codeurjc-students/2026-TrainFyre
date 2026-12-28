package es.codeurjc.students.trainfyre.trips.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Instant;
import java.util.List;

import static es.codeurjc.students.trainfyre.trips.TripTestBuilder.aTrip;
import static es.codeurjc.students.trainfyre.trips.TripTestBuilder.callsFrom;
import static org.assertj.core.api.Assertions.assertThat;

/** The timetable is imported at 09:45. */
class TimetableChangesTest {

    private static final Instant IMPORTED_AT = Instant.parse("2026-12-28T09:45:00Z");
    private static final String GONE = "2026-12-28T09:30:00Z";
    private static final String TO_LEAVE = "2026-12-28T10:00:00Z";
    private static final String TO_LEAVE_LATER = "2026-12-28T10:15:00Z";

    private static Trip departing(String externalId, String departure) {
        return aTrip(externalId).departingAt(departure).build();
    }

    private static TimetableChanges changes(List<Trip> stored, List<Trip> planned) {
        return TimetableChanges.between(stored, planned, IMPORTED_AT);
    }

    private static List<String> idsOf(List<Trip> trips) {
        return trips.stream().map(trip -> trip.getId().tripExternalId()).toList();
    }

    @Test
    void shouldPlanEveryTripOfADayThatHadNoneAlsoTheOnesThatHaveLeft() {
        TimetableChanges changes = changes(List.of(), List.of(departing("T1", GONE), departing("T2", TO_LEAVE)));

        assertThat(idsOf(changes.saved())).containsExactly("T1", "T2");
        assertThat(changes.deleted()).isEmpty();
        assertThat(idsOf(changes.trips())).containsExactly("T1", "T2");
    }

    @ParameterizedTest(name = "a trip planned at {0} that moves to {1} stays at {2}")
    @CsvSource({
            TO_LEAVE + ", " + TO_LEAVE_LATER + ", " + TO_LEAVE_LATER,
            TO_LEAVE + ", " + GONE + ", " + TO_LEAVE,
            GONE + ", " + TO_LEAVE + ", " + GONE
    })
    void shouldOnlyMoveATripWhenBothDeparturesAreAfterTheImport(String before, String planned, String after) {
        TimetableChanges changes = changes(List.of(departing("T1", before)), List.of(departing("T1", planned)));

        assertThat(changes.trips()).singleElement().satisfies(trip -> assertThat(trip.plannedCalls()).isEqualTo(callsFrom(after)));
        assertThat(changes.saved()).hasSize(before.equals(after) ? 0 : 1);
        assertThat(changes.deleted()).isEmpty();
    }

    @Test
    void shouldNotSaveATripThatDoesNotChange() {
        TimetableChanges changes = changes(List.of(departing("T1", TO_LEAVE)), List.of(departing("T1", TO_LEAVE)));

        assertThat(changes.saved()).isEmpty();
        assertThat(idsOf(changes.trips())).containsExactly("T1");
    }

    @Test
    void shouldOnlyAddTheNewTripsThatHaveNotLeft() {
        TimetableChanges changes = changes(
                List.of(departing("T1", TO_LEAVE)), List.of(departing("T1", TO_LEAVE), departing("T2", GONE), departing("T3", TO_LEAVE)));

        assertThat(idsOf(changes.saved())).containsExactly("T3");
        assertThat(idsOf(changes.trips())).containsExactly("T1", "T3");
    }

    @Test
    void shouldOnlyDeleteTheMissingTripsThatHaveNotLeft() {
        TimetableChanges changes = changes(List.of(departing("T1", GONE), departing("T2", TO_LEAVE)), List.of());

        assertThat(idsOf(changes.deleted())).containsExactly("T2");
        assertThat(changes.saved()).isEmpty();
        assertThat(idsOf(changes.trips())).containsExactly("T1");
    }

    @Test
    void shouldNotDeleteATripThatIsCancelledBecauseThePassengersHaveToKnowIt() {
        Trip cancelled = departing("T1", TO_LEAVE);
        cancelled.apply(new Cancellation());

        TimetableChanges changes = changes(List.of(cancelled), List.of());

        assertThat(changes.isEmpty()).isTrue();
        assertThat(idsOf(changes.trips())).containsExactly("T1");
    }

    @Test
    void shouldNotDeleteATripThatHasLeftBeforeItsHour() {
        Trip left = departing("T1", TO_LEAVE);
        String first = left.plannedCalls().getFirst().stopExternalId();
        String last = left.plannedCalls().getLast().stopExternalId();
        left.apply(new Sighting(IMPORTED_AT, VehicleStatus.STOPPED, first, null, null));
        left.apply(new Sighting(IMPORTED_AT.plusSeconds(20), VehicleStatus.IN_TRANSIT, last, null, null));

        assertThat(changes(List.of(left), List.of()).deleted()).isEmpty();
    }
}
