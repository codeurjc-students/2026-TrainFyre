package es.codeurjc.students.trainfyre.trips.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.common.domain.LineSource;
import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.PostgresTestConfiguration;
import es.codeurjc.students.trainfyre.trips.TripTestBuilder;
import es.codeurjc.students.trainfyre.trips.domain.Call;
import es.codeurjc.students.trainfyre.trips.domain.Cancellation;
import es.codeurjc.students.trainfyre.trips.domain.ConcurrentTripUpdateException;
import es.codeurjc.students.trainfyre.trips.domain.Forecast;
import es.codeurjc.students.trainfyre.trips.domain.GeoPoint;
import es.codeurjc.students.trainfyre.trips.domain.LineDay;
import es.codeurjc.students.trainfyre.trips.domain.PlannedCall;
import es.codeurjc.students.trainfyre.trips.domain.Progress;
import es.codeurjc.students.trainfyre.trips.domain.Sighting;
import es.codeurjc.students.trainfyre.trips.domain.StopForecast;
import es.codeurjc.students.trainfyre.trips.domain.TimetableChanges;
import es.codeurjc.students.trainfyre.trips.domain.Trip;
import es.codeurjc.students.trainfyre.trips.domain.VehicleStatus;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.trips.TripTestBuilder.C5_ON_MONDAY;
import static es.codeurjc.students.trainfyre.trips.TripTestBuilder.MONDAY;
import static es.codeurjc.students.trainfyre.trips.TripTestBuilder.aTrip;
import static es.codeurjc.students.trainfyre.trips.TripTestBuilder.callsFrom;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({TripJPARepository.class, PostgresTestConfiguration.class})
class TripPersistenceIntegrationTest {

    @Autowired
    private TripJPARepository adapter;

    @Autowired
    private EntityManager entityManager;

    private void save(Trip... trips) {
        apply(List.of(trips), List.of());
    }

    private void apply(List<Trip> saved, List<Trip> deleted) {
        adapter.apply(new TimetableChanges(saved, deleted, List.of()));
        entityManager.flush();
        entityManager.clear();
    }

    private List<String> storedIds(LineDay lineDay) {
        return adapter.findAllOf(lineDay).stream().map(trip -> trip.getId().tripExternalId()).toList();
    }

    @Test
    void shouldKeepATripWithAllItsStops() {
        List<PlannedCall> calls = List.of(
                new PlannedCall("35012", Instant.parse("2026-12-28T07:09:00Z"), Instant.parse("2026-12-28T07:10:00Z")),
                new PlannedCall("35001", Instant.parse("2026-12-28T08:00:00Z"), Instant.parse("2026-12-28T08:00:30Z")));
        Trip trip = aTrip("T1").withHeadsign("Móstoles").withCalls(calls).build();

        save(trip);

        assertThat(adapter.findAllOf(C5_ON_MONDAY)).singleElement().satisfies(stored -> {
            assertThat(stored.getId()).isEqualTo(trip.getId());
            assertThat(stored.getLineExternalId()).isEqualTo("C5");
            assertThat(stored.getHeadsign()).isEqualTo("Móstoles");
            assertThat(stored.plannedCalls()).isEqualTo(calls);
            assertThat(stored.getVersion()).isZero();
            assertThat(stored.isDetailKept()).isTrue();
        });
    }

    @Test
    void shouldRememberThatTheDetailOfATripIsNotKept() {
        save(aTrip("T1").withoutKeepingItsDetail().build());

        assertThat(adapter.findAllOf(C5_ON_MONDAY)).singleElement().satisfies(stored -> assertThat(stored.isDetailKept()).isFalse());
    }

    @Test
    void shouldFindOnlyTheTripsOfTheLineOnTheDayByTheirDeparture() {
        save(aTrip("T2").departingAt("2026-12-28T09:00:00Z").build(),
                aTrip("T1").departingAt("2026-12-28T10:00:00Z").build(),
                aTrip("other line").on(new LineDay(new LineSource(new DataSource("renfe", "10"), "C4"), MONDAY)).build(),
                aTrip("other map").on(new LineDay(new LineSource(new DataSource("renfe", "20"), "C5"), MONDAY)).build(),
                aTrip("other provider").on(new LineDay(new LineSource(new DataSource("metro", "10"), "C5"), MONDAY)).build(),
                aTrip("T1").on(new LineDay(new LineSource(new DataSource("renfe", "10"), "C5"), MONDAY.plusDays(1))).build());

        assertThat(storedIds(C5_ON_MONDAY)).containsExactly("T2", "T1");
    }

    @Test
    void shouldSaveTheTripsThatChangeAndDeleteTheOnesThatAreMissing() {
        save(aTrip("T1").build(), aTrip("T2").departingAt("2026-12-28T09:00:00Z").build());
        List<Trip> stored = adapter.findAllOf(C5_ON_MONDAY);
        stored.getFirst().reschedule(null, callsFrom("2026-12-28T07:30:00Z"));

        apply(List.of(stored.getFirst()), List.of(stored.getLast()));

        assertThat(adapter.findAllOf(C5_ON_MONDAY)).singleElement().satisfies(trip -> {
            assertThat(trip.getId().tripExternalId()).isEqualTo("T1");
            assertThat(trip.getHeadsign()).isNull();
            assertThat(trip.plannedCalls()).isEqualTo(callsFrom("2026-12-28T07:30:00Z"));
            assertThat(trip.getVersion()).isEqualTo(1L);
        });
    }

    @Test
    void shouldTellWhichTripsOfADayAreStoredInAnotherLine() {
        Trip inOtherLine = aTrip("T1").on(new LineDay(new LineSource(new DataSource("renfe", "10"), "C4"), MONDAY)).build();
        Trip inTheLine = aTrip("T2").build();
        Trip onOtherDay = aTrip("T3").on(new LineDay(new LineSource(new DataSource("renfe", "10"), "C4"), MONDAY.plusDays(1))).build();
        Trip inOtherMap = aTrip("T4").on(new LineDay(new LineSource(new DataSource("renfe", "20"), "C4"), MONDAY)).build();
        save(inOtherLine, inTheLine, onOtherDay, inOtherMap);

        assertThat(adapter.findIdsInOtherLines(C5_ON_MONDAY, Stream.of("T1", "T2", "T3", "T4", "T5").map(id -> aTrip(id).build().getId()).toList()))
                .containsExactly(inOtherLine.getId());
    }

    @Test
    void shouldRejectATripThatAnotherTransactionChanged() {
        save(aTrip("T1").build());
        Trip first = adapter.findAllOf(C5_ON_MONDAY).getFirst();
        Trip second = adapter.findAllOf(C5_ON_MONDAY).getFirst();
        first.reschedule(null, callsFrom("2026-12-28T07:30:00Z"));
        second.reschedule(null, callsFrom("2026-12-28T07:45:00Z"));
        save(first);

        assertThatThrownBy(() -> save(second)).isInstanceOf(ConcurrentTripUpdateException.class);
    }

    @Test
    void shouldTellWhichLinesAndDaysHaveTripsAndDeleteOnlyTheTripsOfOne() {
        LineDay c5OnSunday = on(MONDAY.minusDays(1));
        LineDay c4OnSunday = new LineDay(new LineSource(new DataSource("renfe", "10"), "C4"), MONDAY.minusDays(1));
        save(aTrip("T1").on(c5OnSunday).build(), aTrip("T2").on(c5OnSunday).build(), aTrip("T3").on(c4OnSunday).build(), aTrip("T1").build());
        assertThat(adapter.findLineDays()).containsExactlyInAnyOrder(c5OnSunday, c4OnSunday, C5_ON_MONDAY);

        assertThat(adapter.deleteAllOf(c5OnSunday)).isEqualTo(2);

        assertThat(adapter.findLineDays()).containsExactlyInAnyOrder(c4OnSunday, C5_ON_MONDAY);
    }

    private static final Instant SEEN_AT = Instant.parse("2026-12-28T07:10:00Z");

    private Trip stored(String externalId) {
        return adapter.findAllBetween(new DataSource("renfe", "10"), List.of(externalId), MONDAY, MONDAY).getFirst();
    }

    private void saveAll(Trip... trips) {
        adapter.saveAll(List.of(trips));
        entityManager.clear();
    }

    private static Sighting sighting(Instant seenAt, VehicleStatus status, String stop) {
        return new Sighting(seenAt, status, stop, new GeoPoint(40.25, -3.75), "9AM");
    }

    @Test
    void shouldKeepHowATripGoes() {
        save(aTrip("T1").build());
        Trip trip = stored("T1");
        trip.apply(new Forecast(List.of(new StopForecast("35001", SEEN_AT.plusSeconds(3600), false))));
        trip.apply(sighting(SEEN_AT, VehicleStatus.STOPPED, "35012"));
        trip.apply(sighting(SEEN_AT.plusSeconds(20), VehicleStatus.IN_TRANSIT, "35001"));

        saveAll(trip);

        assertThat(stored("T1").getCalls()).isEqualTo(trip.getCalls()).anyMatch(Call::isMeasured);
        assertThat(stored("T1").getProgress()).isEqualTo(trip.getProgress());
        assertThat(stored("T1").getVersion()).isEqualTo(1L);
    }

    @Test
    void shouldKeepACancelledTripThatNobodyHasSeen() {
        save(aTrip("T1").build());
        Trip trip = stored("T1");
        trip.apply(new Cancellation());

        saveAll(trip);

        assertThat(stored("T1").getProgress()).isEqualTo(new Progress(true, false, null, null, null));
    }

    @Test
    void shouldKeepASightingOfWhichOnlyTheStatusIsKnown() {
        save(aTrip("T1").build());
        Trip trip = stored("T1");
        trip.apply(new Sighting(SEEN_AT, VehicleStatus.IN_TRANSIT, null, null, null));

        saveAll(trip);

        assertThat(stored("T1").getProgress()).isEqualTo(trip.getProgress());
    }

    @Test
    void shouldNotTakeAsAChangeThatTheTrainWasSeenAgain() {
        save(aTrip("T1").build());
        Trip trip = stored("T1");
        trip.apply(sighting(SEEN_AT, VehicleStatus.STOPPED, "35012"));
        trip.apply(sighting(SEEN_AT.plusSeconds(20), VehicleStatus.STOPPED, "35012"));

        saveAll(trip);

        assertThat(stored("T1").getProgress().lastSighting().seenAt()).isEqualTo(SEEN_AT.plusSeconds(20));
        assertThat(stored("T1").getProgress().stillSince()).isEqualTo(SEEN_AT);
        assertThat(stored("T1").getVersion()).isZero();
    }

    @Test
    void shouldReadATripThatWasStoredBeforeItsProgressWasKept() {
        save(aTrip("T1").build());
        entityManager.createNativeQuery("""
                UPDATE trip SET calls = '[{"stop": "35012", "arrival": "2026-12-28T07:10:00Z", "departure": "2026-12-28T07:10:00Z"},
                                          {"stop": "35001", "arrival": "2026-12-28T08:00:00Z", "departure": "2026-12-28T08:00:00Z"}]'
                """).executeUpdate();

        assertThat(stored("T1").getCalls()).isEqualTo(aTrip("T1").build().getCalls());
    }

    @Test
    void shouldFindTheTripsOfAMapByTheirIdsAroundADay() {
        save(aTrip("T1").on(on(MONDAY.minusDays(2))).build(), aTrip("T1").on(on(MONDAY.minusDays(1))).build(), aTrip("T1").build(),
                aTrip("T1").on(on(MONDAY.plusDays(1))).build(), aTrip("T1").on(on(MONDAY.plusDays(2))).build(),
                aTrip("T2").build(), aTrip("T1").on(new LineDay(new LineSource(new DataSource("renfe", "20"), "C5"), MONDAY)).build());

        assertThat(adapter.findAllBetween(new DataSource("renfe", "10"), List.of("T1", "T3"), MONDAY.minusDays(1), MONDAY.plusDays(1)))
                .extracting(trip -> trip.getId().serviceDate())
                .containsExactlyInAnyOrder(MONDAY.minusDays(1), MONDAY, MONDAY.plusDays(1));
    }

    private static Trip seenAt(Instant instant, TripTestBuilder builder) {
        Trip trip = builder.build();
        trip.apply(sighting(instant, VehicleStatus.STOPPED, "35012"));
        return trip;
    }

    @Test
    void shouldFindTheTripsOfALineSeenSinceAnInstantByTheirDepartureAlsoTheOnesOfTheDayBefore() {
        save(seenAt(SEEN_AT, aTrip("later").departingAt("2026-12-28T00:30:00Z")),
                seenAt(SEEN_AT.plusSeconds(60), aTrip("the day before").on(on(MONDAY.minusDays(1))).departingAt("2026-12-27T23:50:00Z")),
                seenAt(SEEN_AT.minusSeconds(1), aTrip("seen before")),
                aTrip("never seen").build(),
                seenAt(SEEN_AT, aTrip("other line").on(new LineDay(new LineSource(new DataSource("renfe", "10"), "C4"), MONDAY))),
                seenAt(SEEN_AT, aTrip("other map").on(new LineDay(new LineSource(new DataSource("renfe", "20"), "C5"), MONDAY))),
                seenAt(SEEN_AT, aTrip("other provider").on(new LineDay(new LineSource(new DataSource("metro", "10"), "C5"), MONDAY))));

        assertThat(adapter.findAllSeenSince(new LineSource(new DataSource("renfe", "10"), "C5"), SEEN_AT))
                .extracting(trip -> trip.getId().tripExternalId())
                .containsExactly("the day before", "later");
    }

    @Test
    void shouldFindTheTripsOfALineThatDepartSinceAnInstantByTheirDeparture() {
        save(aTrip("tomorrow").on(on(MONDAY.plusDays(1))).departingAt("2026-12-29T07:00:00Z").build(),
                aTrip("exact").departingAt("2026-12-28T07:00:00Z").build(),
                aTrip("before").departingAt("2026-12-28T06:59:59Z").build(),
                aTrip("other line").on(new LineDay(new LineSource(new DataSource("renfe", "10"), "C4"), MONDAY)).build(),
                aTrip("other map").on(new LineDay(new LineSource(new DataSource("renfe", "20"), "C5"), MONDAY)).build(),
                aTrip("other provider").on(new LineDay(new LineSource(new DataSource("metro", "10"), "C5"), MONDAY)).build());

        assertThat(adapter.findAllDepartingSince(new LineSource(new DataSource("renfe", "10"), "C5"), Instant.parse("2026-12-28T07:00:00Z")))
                .extracting(trip -> trip.getId().tripExternalId())
                .containsExactly("exact", "tomorrow");
    }

    /** The only trip of the map is of another line, and departs at 07:10. */
    @ParameterizedTest(name = "{0}, {1}, {2} until {3}: {4}")
    @CsvSource({
            "renfe, 10, 2026-12-28, 2026-12-28T07:10:00Z, true",
            "renfe, 10, 2026-12-28, 2026-12-28T07:09:59Z, false",
            "renfe, 10, 2026-12-29, 2026-12-28T07:10:00Z, true",
            "renfe, 10, 2026-12-30, 2026-12-28T07:10:00Z, false",
            "renfe, 20, 2026-12-28, 2026-12-28T07:10:00Z, false",
            "metro, 10, 2026-12-28, 2026-12-28T07:10:00Z, false"})
    void shouldTellWhetherTheServiceOfAMapHasBegunThatDayOrTheOneBefore(String provider, String map, LocalDate day, Instant now, boolean begun) {
        save(aTrip("T1").on(new LineDay(new LineSource(new DataSource("renfe", "10"), "C4"), MONDAY)).build());

        assertThat(adapter.hasServiceBegun(new DataSource(provider, map), day, now)).isEqualTo(begun);
    }

    private static LineDay on(LocalDate serviceDate) {
        return new LineDay(new LineSource(new DataSource("renfe", "10"), "C5"), serviceDate);
    }

    @Test
    void shouldNotSaveNorDeleteATripThatAnotherTransactionChanged() {
        save(aTrip("T1").build());
        Trip first = stored("T1");
        Trip second = stored("T1");
        first.apply(new Cancellation());
        second.apply(new Cancellation());
        saveAll(first);
        List<Trip> outdated = List.of(second);
        TimetableChanges deletion = new TimetableChanges(List.of(), outdated, List.of());

        assertThatThrownBy(() -> adapter.saveAll(outdated)).isInstanceOf(ConcurrentTripUpdateException.class);
        entityManager.clear();
        assertThatThrownBy(() -> adapter.apply(deletion)).isInstanceOf(ConcurrentTripUpdateException.class);
    }

    @Test
    void shouldNotWriteTheStopsAgainWhenTheTrainIsOnlySeen() {
        save(aTrip("T1").build());
        entityManager.createNativeQuery("""
                CREATE FUNCTION reject_stops() RETURNS trigger LANGUAGE plpgsql AS
                'BEGIN RAISE EXCEPTION ''the stops were written''; END'
                """).executeUpdate();
        entityManager.createNativeQuery("CREATE TRIGGER reject_stops BEFORE UPDATE OF calls ON trip EXECUTE FUNCTION reject_stops()").executeUpdate();
        Trip trip = stored("T1");
        trip.apply(sighting(SEEN_AT, VehicleStatus.STOPPED, "35012"));

        saveAll(trip);

        assertThat(stored("T1").getProgress().lastSighting().seenAt()).isEqualTo(SEEN_AT);
    }
}
