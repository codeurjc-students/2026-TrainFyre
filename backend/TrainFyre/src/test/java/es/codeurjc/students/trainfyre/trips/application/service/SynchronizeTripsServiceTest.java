package es.codeurjc.students.trainfyre.trips.application.service;

import es.codeurjc.students.trainfyre.common.domain.LineSource;
import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.trips.application.port.in.SynchronizeTripsCommand;
import es.codeurjc.students.trainfyre.trips.application.port.out.LineServiceDayPublisherPort;
import es.codeurjc.students.trainfyre.trips.application.port.out.TripPort;
import es.codeurjc.students.trainfyre.trips.domain.Cancellation;
import es.codeurjc.students.trainfyre.trips.domain.ConcurrentTripUpdateException;
import es.codeurjc.students.trainfyre.trips.domain.LineDay;
import es.codeurjc.students.trainfyre.trips.domain.TimetableChanges;
import es.codeurjc.students.trainfyre.trips.domain.Trip;
import es.codeurjc.students.trainfyre.trips.domain.event.LineServiceDaySynchronized;
import es.codeurjc.students.trainfyre.trips.domain.event.TripSummary;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;

import static es.codeurjc.students.trainfyre.trips.TripTestBuilder.C5_ON_MONDAY;
import static es.codeurjc.students.trainfyre.trips.TripTestBuilder.MONDAY;
import static es.codeurjc.students.trainfyre.trips.TripTestBuilder.aTrip;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SynchronizeTripsServiceTest {

    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");
    private static final Instant IMPORTED_AT = Instant.parse("2026-12-28T09:45:00Z");
    private static final String TO_LEAVE = "2026-12-28T10:00:00Z";

    @Mock
    private TripPort tripPort;
    @Mock
    private LineServiceDayPublisherPort publisher;
    @InjectMocks
    private SynchronizeTripsService service;

    private static SynchronizeTripsCommand command(LineDay lineDay, Instant importedAt, List<Trip> trips) {
        return new SynchronizeTripsCommand(lineDay, MADRID, importedAt, trips);
    }

    private LineServiceDaySynchronized published() {
        ArgumentCaptor<LineServiceDaySynchronized> event = ArgumentCaptor.forClass(LineServiceDaySynchronized.class);
        verify(publisher).publish(event.capture());
        return event.getValue();
    }

    @Test
    void shouldSaveWhatChangesAndThenPublishTheWholeDay() {
        Trip gone = aTrip("T1").departingAt("2026-12-28T07:10:00Z").build();
        Trip missing = aTrip("T2").departingAt(TO_LEAVE).build();
        Trip added = aTrip("T3").departingAt(TO_LEAVE).build();
        when(tripPort.findAllOf(C5_ON_MONDAY)).thenReturn(List.of(gone, missing));

        service.execute(command(C5_ON_MONDAY, IMPORTED_AT, List.of(added)));

        InOrder order = inOrder(tripPort, publisher);
        order.verify(tripPort).apply(new TimetableChanges(List.of(added), List.of(missing), List.of(gone, added)));
        order.verify(publisher).publish(new LineServiceDaySynchronized(new LineSource(new DataSource("renfe", "10"), "C5"), MONDAY, List.of(
                new TripSummary("T1", gone.departure(), gone.arrival(), false, 0, null),
                new TripSummary("T3", added.departure(), added.arrival(), false, 0, null))));
    }

    @Test
    void shouldPublishTheDayAgainAlthoughNothingChanges() {
        when(tripPort.findAllOf(C5_ON_MONDAY)).thenReturn(List.of(aTrip("T1").departingAt(TO_LEAVE).build()));

        service.execute(command(C5_ON_MONDAY, IMPORTED_AT, List.of(aTrip("T1").departingAt(TO_LEAVE).build())));

        verify(tripPort, never()).apply(any());
        assertThat(published().trips()).hasSize(1);
    }

    @ParameterizedTest(name = "imported at {0}, the trips of {1} are kept: {2}")
    @CsvSource({
            "2026-12-28T09:45:00Z, 2026-12-28, true",
            "2026-12-28T09:45:00Z, 2026-12-29, true",
            "2026-12-28T09:45:00Z, 2026-12-30, false",
            "2026-12-28T23:30:00Z, 2026-12-30, true"
    })
    void shouldOnlyKeepTheTripsOfTodayAndTomorrowInTheZoneOfTheMap(Instant importedAt, LocalDate serviceDate, boolean kept) {
        LineDay lineDay = new LineDay(new LineSource(new DataSource("renfe", "10"), "C5"), serviceDate);
        List<Trip> trips = List.of(aTrip("T1").on(lineDay).departingAt(serviceDate + "T10:00:00Z").build());

        service.execute(command(lineDay, importedAt, trips));

        if (kept) verify(tripPort).apply(new TimetableChanges(trips, List.of(), trips));
        else verifyNoInteractions(tripPort);
        assertThat(published().trips()).hasSize(1);
    }

    @Test
    void shouldLeaveOutTheTripsThatAreStoredInAnotherLine() {
        Trip moved = aTrip("T1").departingAt(TO_LEAVE).build();
        Trip added = aTrip("T2").departingAt(TO_LEAVE).build();
        when(tripPort.findIdsInOtherLines(C5_ON_MONDAY, List.of(moved.getId(), added.getId()))).thenReturn(Set.of(moved.getId()));

        service.execute(command(C5_ON_MONDAY, IMPORTED_AT, List.of(moved, added)));

        verify(tripPort).apply(new TimetableChanges(List.of(added), List.of(), List.of(added)));
        assertThat(published().trips()).extracting(TripSummary::tripExternalId).containsExactly("T2");
    }

    @Test
    void shouldNotPublishADayThatCouldNotBeSaved() {
        IllegalStateException failure = new IllegalStateException("the database is down");
        doThrow(failure).when(tripPort).apply(any());

        assertThatThrownBy(() -> service.execute(command(C5_ON_MONDAY, IMPORTED_AT, List.of(aTrip("T1").build())))).isSameAs(failure);

        verifyNoInteractions(publisher);
    }

    @Test
    void shouldPublishHowTheTripsOfTodayGoAndNotOnlyTheirPlan() {
        Trip cancelled = aTrip("T1").departingAt(TO_LEAVE).build();
        cancelled.apply(new Cancellation());
        when(tripPort.findAllOf(C5_ON_MONDAY)).thenReturn(List.of(cancelled));

        service.execute(command(C5_ON_MONDAY, IMPORTED_AT, List.of(aTrip("T1").departingAt(TO_LEAVE).build())));

        assertThat(published().trips()).singleElement().satisfies(trip -> assertThat(trip.cancelled()).isTrue());
    }

    @Test
    void shouldReadTheTripsAgainWhenAReadingOfTheTrainsChangesThemAtTheSameTime() {
        Trip added = aTrip("T1").departingAt(TO_LEAVE).build();
        doThrow(new ConcurrentTripUpdateException("changed")).doNothing().when(tripPort).apply(any());

        service.execute(command(C5_ON_MONDAY, IMPORTED_AT, List.of(added)));

        verify(tripPort, times(2)).findAllOf(C5_ON_MONDAY);
        assertThat(published().trips()).hasSize(1);
    }
}
