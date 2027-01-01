package es.codeurjc.students.trainfyre.statistics.application;

import es.codeurjc.students.trainfyre.common.domain.LineSource;
import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.WithdrawServiceDaysCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.out.LineServiceDayPort;
import es.codeurjc.students.trainfyre.statistics.application.service.WithdrawServiceDaysService;
import es.codeurjc.students.trainfyre.statistics.domain.ConcurrentLineServiceDayUpdateException;
import es.codeurjc.students.trainfyre.statistics.domain.LineServiceDay;
import es.codeurjc.students.trainfyre.statistics.domain.LineServiceDayId;
import es.codeurjc.students.trainfyre.statistics.domain.ServedTrip;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static es.codeurjc.students.trainfyre.statistics.LineServiceDayTestBuilder.MONDAY;
import static es.codeurjc.students.trainfyre.statistics.LineServiceDayTestBuilder.aTrip;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WithdrawServiceDaysServiceTest {

    private static final Instant IMPORTED_AT = Instant.parse("2026-12-28T09:45:00Z");
    private static final ServedTrip GONE = aTrip("T1", "2026-12-28T07:10:00Z");
    private static final ServedTrip TO_LEAVE = aTrip("T2", "2026-12-28T10:00:00Z");
    private static final LineServiceDayId WITHDRAWN = new LineServiceDayId(new LineSource(new DataSource("renfe", "10"), "C9"), MONDAY);

    @Mock
    private LineServiceDayPort port;
    @InjectMocks
    private WithdrawServiceDaysService service;

    private void withdraw() {
        service.execute(new WithdrawServiceDaysCommand(new DataSource("renfe", "10"), Set.of("C5"), IMPORTED_AT, Set.of(MONDAY, MONDAY.plusDays(1))));
    }

    private void givenStored(ServedTrip... trips) {
        when(port.findById(WITHDRAWN)).thenAnswer(_ ->
                Optional.of(LineServiceDay.reconstitute(WITHDRAWN, 3L, false, List.of(trips), List.of())));
    }

    @Test
    void shouldRemoveTheTripsToComeOnlyFromTheDaysOfTheTimetableOfTheLinesOfTheMapThatItDoesNotHave() {
        when(port.findAllOpenIds()).thenReturn(List.of(
                WITHDRAWN,
                new LineServiceDayId(new LineSource(new DataSource("renfe", "10"), "C5"), MONDAY),
                new LineServiceDayId(new LineSource(new DataSource("renfe", "10"), "C9"), MONDAY.minusDays(1)),
                new LineServiceDayId(new LineSource(new DataSource("renfe", "20"), "C9"), MONDAY),
                new LineServiceDayId(new LineSource(new DataSource("metro", "10"), "C9"), MONDAY)));
        givenStored(GONE, TO_LEAVE);

        withdraw();

        ArgumentCaptor<LineServiceDay> saved = ArgumentCaptor.forClass(LineServiceDay.class);
        verify(port).save(saved.capture());
        assertThat(saved.getValue().getId()).isEqualTo(WITHDRAWN);
        assertThat(saved.getValue().getTrips()).containsExactly(GONE);
        verify(port).findById(WITHDRAWN);
        verifyNoMoreInteractions(port);
    }

    @Test
    void shouldNotSaveADayThatDoesNotChange() {
        when(port.findAllOpenIds()).thenReturn(List.of(WITHDRAWN));
        givenStored(GONE);

        withdraw();

        verify(port, never()).save(any());
    }

    @Test
    void shouldReadTheDayAgainOnceWhenItWasChangedAtTheSameTime() {
        when(port.findAllOpenIds()).thenReturn(List.of(WITHDRAWN));
        givenStored(TO_LEAVE);
        doThrow(new ConcurrentLineServiceDayUpdateException("changed")).doNothing().when(port).save(any());

        withdraw();

        verify(port, times(2)).save(any());
    }

    @Test
    void shouldGoOnWithTheOtherDaysWhenOneFails() {
        LineServiceDayId failing = new LineServiceDayId(new LineSource(new DataSource("renfe", "10"), "C9"), MONDAY.plusDays(1));
        when(port.findAllOpenIds()).thenReturn(List.of(failing, WITHDRAWN));
        when(port.findById(failing)).thenThrow(new IllegalStateException("the database is down"));
        givenStored(TO_LEAVE);

        withdraw();

        verify(port).save(any());
    }
}
