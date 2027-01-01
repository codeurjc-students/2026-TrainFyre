package es.codeurjc.students.trainfyre.trips.application.service;

import es.codeurjc.students.trainfyre.common.domain.LineSource;
import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.trips.application.port.in.ReportedTrip;
import es.codeurjc.students.trainfyre.trips.application.port.in.TrackTripsCommand;
import es.codeurjc.students.trainfyre.trips.application.port.out.TripPort;
import es.codeurjc.students.trainfyre.trips.domain.Cancellation;
import es.codeurjc.students.trainfyre.trips.domain.ConcurrentTripUpdateException;
import es.codeurjc.students.trainfyre.trips.domain.Forecast;
import es.codeurjc.students.trainfyre.trips.domain.LineDay;
import es.codeurjc.students.trainfyre.trips.domain.Sighting;
import es.codeurjc.students.trainfyre.trips.domain.Trip;
import es.codeurjc.students.trainfyre.trips.domain.VehicleStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

import static es.codeurjc.students.trainfyre.trips.TripTestBuilder.MONDAY;
import static es.codeurjc.students.trainfyre.trips.TripTestBuilder.aTrip;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith({MockitoExtension.class, OutputCaptureExtension.class})
@ResourceLock(Resources.SYSTEM_OUT)
class TrackTripsServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-28T07:30:00Z");
    private static final Sighting SIGHTING = new Sighting(NOW, VehicleStatus.IN_TRANSIT, "35001", null, null);

    @Mock
    private TripPort tripPort;
    @InjectMocks
    private TrackTripsService service;

    private void givenStored(Trip... trips) {
        when(tripPort.findAllBetween(eq(new DataSource("renfe", "10")), anyCollection(), eq(MONDAY.minusDays(1)), eq(MONDAY.plusDays(1))))
                .thenReturn(List.of(trips));
    }

    private void track(ReportedTrip... trips) {
        service.execute(new TrackTripsCommand(new DataSource("renfe", "10"), NOW, List.of(trips)));
    }

    private static ReportedTrip[] seen(String... externalIds) {
        return Arrays.stream(externalIds).map(id -> new ReportedTrip(id, SIGHTING)).toArray(ReportedTrip[]::new);
    }

    private static Trip tripOn(int day) {
        return aTrip("T1").on(new LineDay(new LineSource(new DataSource("renfe", "10"), "C5"), MONDAY.plusDays(day)))
                .departingAt(MONDAY.plusDays(day) + "T07:10:00Z").build();
    }

    @Test
    void shouldSaveTogetherTheTripsThatChange() {
        Trip seen = aTrip("T1").build();
        Trip cancelled = aTrip("T2").build();
        Trip unchanged = aTrip("T3").build();
        givenStored(seen, cancelled, unchanged);

        track(new ReportedTrip("T1", SIGHTING), new ReportedTrip("T2", new Cancellation()), new ReportedTrip("T3", new Forecast(List.of())));

        verify(tripPort).saveAll(Set.of(seen, cancelled));
        assertThat(seen.getProgress().lastSighting()).isEqualTo(SIGHTING);
        assertThat(cancelled.getProgress().cancelled()).isTrue();
    }

    @Test
    void shouldNotWriteWhenNothingChanges() {
        givenStored(aTrip("T1").build());

        track(new ReportedTrip("T1", new Forecast(List.of())));

        verify(tripPort, never()).saveAll(any());
    }

    @Test
    void shouldChooseTheServiceDayWhosePlanIsNearestWhenAnIdIsRepeatedEveryDay() {
        Trip yesterday = tripOn(-1);
        Trip today = tripOn(0);
        Trip tomorrow = tripOn(1);
        givenStored(yesterday, today, tomorrow);

        track(seen("T1"));

        verify(tripPort).saveAll(Set.of(today));
    }

    @Test
    void shouldIgnoreWhatIsSaidOfATripThreeHoursAfterItsPlannedArrival() {
        Trip over = aTrip("T1").departingAt("2026-12-28T03:39:59Z").build();
        Trip late = aTrip("T2").departingAt("2026-12-28T03:40:00Z").build();
        givenStored(over, late);

        track(seen("T1", "T2"));

        verify(tripPort).saveAll(Set.of(late));
        assertThat(over.getProgress().lastSighting()).isNull();
    }

    @Test
    void shouldIgnoreATripThatTheTimetableDoesNotHaveAndGoOnWithTheOthers() {
        Trip known = aTrip("T1").build();
        givenStored(known);

        track(seen("unknown", "T1"));

        verify(tripPort).saveAll(Set.of(known));
    }

    @Test
    void shouldOnlyLogHowManyTrainsAreNotInTheTimetableWhenTheNumberChanges(CapturedOutput output) {
        givenStored(aTrip("T1").build());

        track(seen("T1"));
        assertThat(output).doesNotContain("timetable");

        track(seen("T1", "unknown"));
        track(seen("T1", "other"));
        track(new ReportedTrip("T1", new Forecast(List.of())));
        track(seen("T1", "other"));

        assertThat(output.getOut().lines().filter(line -> line.contains("1 trains of the map renfe/10"))).hasSize(1);
    }

    @Test
    void shouldReadTheTripsAgainOnceWhenATimetableChangesThemAtTheSameTime() {
        when(tripPort.findAllBetween(any(), any(), any(), any())).thenAnswer(_ -> List.of(aTrip("T1").build()));
        doThrow(new ConcurrentTripUpdateException("changed")).doNothing().when(tripPort).saveAll(any());

        track(seen("T1"));

        verify(tripPort, times(2)).findAllBetween(any(), any(), any(), any());
        verify(tripPort, times(2)).saveAll(any());
    }

    @Test
    void shouldGiveUpAtTheSecondConflict() {
        when(tripPort.findAllBetween(any(), any(), any(), any())).thenAnswer(_ -> List.of(aTrip("T1").build()));
        ConcurrentTripUpdateException conflict = new ConcurrentTripUpdateException("changed");
        doThrow(conflict).when(tripPort).saveAll(any());

        assertThatThrownBy(() -> track(seen("T1"))).isSameAs(conflict);
    }
}
