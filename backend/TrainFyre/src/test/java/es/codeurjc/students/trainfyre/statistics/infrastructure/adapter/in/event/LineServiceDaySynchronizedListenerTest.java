package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.event;

import es.codeurjc.students.trainfyre.common.domain.LineSource;
import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.statistics.application.port.in.SynchronizeLineServiceDayUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.SynchronizeLineServiceDayCommand;
import es.codeurjc.students.trainfyre.statistics.domain.FinalDelay;
import es.codeurjc.students.trainfyre.statistics.domain.ServedTrip;
import es.codeurjc.students.trainfyre.trips.domain.event.LineServiceDaySynchronized;
import es.codeurjc.students.trainfyre.trips.domain.event.TripSummary;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static es.codeurjc.students.trainfyre.statistics.LineServiceDayTestBuilder.C5_ON_MONDAY;
import static es.codeurjc.students.trainfyre.statistics.LineServiceDayTestBuilder.MONDAY;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class LineServiceDaySynchronizedListenerTest {

    @Test
    void shouldSynchronizeTheDayWithTheTripsOfTheEvent() {
        SynchronizeLineServiceDayUseCase useCase = mock(SynchronizeLineServiceDayUseCase.class);
        Instant departure = Instant.parse("2026-12-28T07:10:00Z");
        Instant arrival = Instant.parse("2026-12-28T08:00:00Z");
        Duration delay = Duration.ofMinutes(4);

        new LineServiceDaySynchronizedListener(useCase).onLineServiceDaySynchronized(new LineServiceDaySynchronized(
                new LineSource(new DataSource("renfe", "10"), "C5"), MONDAY, List.of(new TripSummary("T1", departure, arrival, true, 2,
                        es.codeurjc.students.trainfyre.trips.domain.event.FinalDelay.forecast(delay)))));

        verify(useCase).execute(new SynchronizeLineServiceDayCommand(
                C5_ON_MONDAY, List.of(ServedTrip.of("T1", departure, arrival, true, 2, new FinalDelay(delay, true)))));
    }
}
