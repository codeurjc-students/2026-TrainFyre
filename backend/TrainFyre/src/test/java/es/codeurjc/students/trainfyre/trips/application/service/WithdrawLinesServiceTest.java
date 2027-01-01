package es.codeurjc.students.trainfyre.trips.application.service;

import es.codeurjc.students.trainfyre.common.domain.LineSource;
import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.trips.application.port.in.SynchronizeTripsCommand;
import es.codeurjc.students.trainfyre.trips.application.port.in.SynchronizeTripsUseCase;
import es.codeurjc.students.trainfyre.trips.application.port.in.WithdrawLinesCommand;
import es.codeurjc.students.trainfyre.trips.application.port.out.TripPort;
import es.codeurjc.students.trainfyre.trips.domain.LineDay;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;

import static es.codeurjc.students.trainfyre.trips.TripTestBuilder.MONDAY;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class WithdrawLinesServiceTest {

    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");
    private static final Instant IMPORTED_AT = Instant.parse("2026-12-28T09:45:00Z");

    @Test
    void shouldLeaveWithoutTripsOnlyTheDaysOfTheTimetableOfTheLinesOfTheMapThatItDoesNotHave() {
        TripPort tripPort = mock(TripPort.class);
        SynchronizeTripsUseCase synchronizeTrips = mock(SynchronizeTripsUseCase.class);
        LineDay withdrawn = new LineDay(new LineSource(new DataSource("renfe", "10"), "C9"), MONDAY);
        when(tripPort.findLineDays()).thenReturn(List.of(
                withdrawn,
                new LineDay(new LineSource(new DataSource("renfe", "10"), "C5"), MONDAY),
                new LineDay(new LineSource(new DataSource("renfe", "10"), "C9"), MONDAY.minusDays(1)),
                new LineDay(new LineSource(new DataSource("renfe", "20"), "C9"), MONDAY),
                new LineDay(new LineSource(new DataSource("metro", "10"), "C9"), MONDAY)));

        new WithdrawLinesService(tripPort, synchronizeTrips).execute(
                new WithdrawLinesCommand(new DataSource("renfe", "10"), Set.of("C5"), MADRID, IMPORTED_AT, Set.of(MONDAY, MONDAY.plusDays(1))));

        verify(synchronizeTrips).execute(new SynchronizeTripsCommand(withdrawn, MADRID, IMPORTED_AT, List.of()));
        verifyNoMoreInteractions(synchronizeTrips);
    }

    @Test
    void shouldGoOnWithTheOtherDaysWhenOneFails() {
        TripPort tripPort = mock(TripPort.class);
        SynchronizeTripsUseCase synchronizeTrips = mock(SynchronizeTripsUseCase.class);
        LineDay today = new LineDay(new LineSource(new DataSource("renfe", "10"), "C9"), MONDAY);
        LineDay tomorrow = new LineDay(new LineSource(new DataSource("renfe", "10"), "C9"), MONDAY.plusDays(1));
        when(tripPort.findLineDays()).thenReturn(List.of(today, tomorrow));
        when(synchronizeTrips.execute(new SynchronizeTripsCommand(today, MADRID, IMPORTED_AT, List.of())))
                .thenThrow(new IllegalStateException("the database is down"));

        new WithdrawLinesService(tripPort, synchronizeTrips).execute(new WithdrawLinesCommand(
                new DataSource("renfe", "10"), Set.of("C5"), MADRID, IMPORTED_AT, Set.of(MONDAY, MONDAY.plusDays(1))));

        verify(synchronizeTrips).execute(new SynchronizeTripsCommand(tomorrow, MADRID, IMPORTED_AT, List.of()));
    }
}
