package es.codeurjc.students.trainfyre.trips.infrastructure.adapter.in.event;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.ingest.domain.ScheduledCall;
import es.codeurjc.students.trainfyre.ingest.domain.ScheduledTrip;
import es.codeurjc.students.trainfyre.ingest.domain.TimetableReported;
import es.codeurjc.students.trainfyre.trips.application.port.in.SynchronizeTripsCommand;
import es.codeurjc.students.trainfyre.trips.application.port.in.SynchronizeTripsUseCase;
import es.codeurjc.students.trainfyre.trips.domain.PlannedCall;
import es.codeurjc.students.trainfyre.trips.domain.TripId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;

import static es.codeurjc.students.trainfyre.ingest.TimetableReportedTestBuilder.aTimetableReported;
import static es.codeurjc.students.trainfyre.trips.TripTestBuilder.C5_ON_MONDAY;
import static es.codeurjc.students.trainfyre.trips.TripTestBuilder.MONDAY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class TimetableReportedListenerTest {

    private static final Instant ARRIVAL = Instant.parse("2026-12-28T07:09:00Z");
    private static final Instant DEPARTURE = Instant.parse("2026-12-28T07:10:00Z");
    private static final Instant END = Instant.parse("2026-12-28T08:00:00Z");

    @Mock
    private SynchronizeTripsUseCase synchronizeTripsUseCase;
    @InjectMocks
    private TimetableReportedListener listener;

    @Test
    void shouldTranslateTheReportIntoTripsOfThisModule() {
        TimetableReported report = aTimetableReported().withTrips(List.of(new ScheduledTrip("T1", "Humanes", List.of(
                new ScheduledCall("35012", ARRIVAL, DEPARTURE), new ScheduledCall("35001", END, END))))).build();

        listener.onTimetableReported(report);

        ArgumentCaptor<SynchronizeTripsCommand> captor = ArgumentCaptor.forClass(SynchronizeTripsCommand.class);
        verify(synchronizeTripsUseCase).execute(captor.capture());
        SynchronizeTripsCommand command = captor.getValue();
        assertThat(command.lineDay()).isEqualTo(C5_ON_MONDAY);
        assertThat(command.timezone()).isEqualTo(report.timezone());
        assertThat(command.importedAt()).isEqualTo(report.importedAt());
        assertThat(command.trips()).singleElement().satisfies(trip -> {
            assertThat(trip.getId()).isEqualTo(new TripId(new DataSource("renfe", "10"), "T1", MONDAY));
            assertThat(trip.getLineExternalId()).isEqualTo("C5");
            assertThat(trip.getHeadsign()).isEqualTo("Humanes");
            assertThat(trip.plannedCalls()).containsExactly(new PlannedCall("35012", ARRIVAL, DEPARTURE), new PlannedCall("35001", END, END));
            assertThat(trip.isDetailKept()).isTrue();
        });
    }

    @Test
    void shouldTellTheTripsWhoseDetailIsNotKept() {
        listener.onTimetableReported(aTimetableReported().withoutKeepingItsDetail().build());

        ArgumentCaptor<SynchronizeTripsCommand> captor = ArgumentCaptor.forClass(SynchronizeTripsCommand.class);
        verify(synchronizeTripsUseCase).execute(captor.capture());
        assertThat(captor.getValue().trips()).singleElement().satisfies(trip -> assertThat(trip.isDetailKept()).isFalse());
    }

    @Test
    void shouldLetTheFailureReachThePublisher() {
        IllegalStateException failure = new IllegalStateException("the trips could not be saved");
        doThrow(failure).when(synchronizeTripsUseCase).execute(any());

        assertThatThrownBy(() -> listener.onTimetableReported(aTimetableReported().build())).isSameAs(failure);
    }
}
