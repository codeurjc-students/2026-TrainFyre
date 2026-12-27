package es.codeurjc.students.trainfyre.statistics.application;

import es.codeurjc.students.trainfyre.statistics.application.port.in.command.SynchronizeLineServiceDayCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.out.LineServiceDayPort;
import es.codeurjc.students.trainfyre.statistics.application.service.SynchronizeLineServiceDayService;
import es.codeurjc.students.trainfyre.statistics.domain.ConcurrentLineServiceDayUpdateException;
import es.codeurjc.students.trainfyre.statistics.domain.LineServiceDay;
import es.codeurjc.students.trainfyre.statistics.domain.ServedTrip;
import es.codeurjc.students.trainfyre.statistics.domain.ServiceHour;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static es.codeurjc.students.trainfyre.statistics.LineServiceDayTestBuilder.C5_ON_MONDAY;
import static es.codeurjc.students.trainfyre.statistics.LineServiceDayTestBuilder.aTrip;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SynchronizeLineServiceDayServiceTest {

    private static final ServedTrip FIRST = aTrip("T1", "2026-12-28T07:10:00Z");
    private static final ServedTrip SECOND = aTrip("T2", "2026-12-28T10:00:00Z");

    @Mock
    private LineServiceDayPort lineServiceDayPort;
    @InjectMocks
    private SynchronizeLineServiceDayService service;

    private void synchronizeWith(ServedTrip... trips) {
        service.execute(new SynchronizeLineServiceDayCommand(C5_ON_MONDAY, List.of(trips)));
    }

    private List<ServedTrip> savedTrips() {
        ArgumentCaptor<LineServiceDay> saved = ArgumentCaptor.forClass(LineServiceDay.class);
        verify(lineServiceDayPort).save(saved.capture());
        assertThat(saved.getValue().getId()).isEqualTo(C5_ON_MONDAY);
        return saved.getValue().getTrips();
    }

    private static LineServiceDay stored(ServedTrip... trips) {
        return LineServiceDay.reconstitute(C5_ON_MONDAY, 3L, false, List.of(trips), List.of());
    }

    @Test
    void shouldCreateTheDayTheFirstTime() {
        when(lineServiceDayPort.findById(C5_ON_MONDAY)).thenReturn(Optional.empty());

        synchronizeWith(FIRST);

        assertThat(savedTrips()).containsExactly(FIRST);
    }

    @Test
    void shouldAlsoCreateADayWithoutService() {
        when(lineServiceDayPort.findById(C5_ON_MONDAY)).thenReturn(Optional.empty());

        synchronizeWith();

        assertThat(savedTrips()).isEmpty();
    }

    @Test
    void shouldReplaceTheTripsOfTheStoredDay() {
        when(lineServiceDayPort.findById(C5_ON_MONDAY)).thenReturn(Optional.of(stored(FIRST)));

        synchronizeWith(SECOND);

        assertThat(savedTrips()).containsExactly(SECOND);
    }

    @Test
    void shouldNotSaveADayThatDoesNotChange() {
        when(lineServiceDayPort.findById(C5_ON_MONDAY)).thenReturn(Optional.of(stored(FIRST)));

        synchronizeWith(FIRST);

        verify(lineServiceDayPort, never()).save(any());
    }

    @Test
    void shouldLeaveACompactedDayAsItIs() {
        LineServiceDay compacted = LineServiceDay.reconstitute(
                C5_ON_MONDAY, 3L, true, List.of(), List.of(ServiceHour.of(FIRST.departure(), List.of(FIRST))));
        when(lineServiceDayPort.findById(C5_ON_MONDAY)).thenReturn(Optional.of(compacted));

        synchronizeWith(FIRST, SECOND);

        verify(lineServiceDayPort, never()).save(any());
    }

    @Test
    void shouldReadTheDayAgainAndTryOnceMoreWhenItWasChangedAtTheSameTime() {
        when(lineServiceDayPort.findById(C5_ON_MONDAY)).thenAnswer(call -> Optional.of(stored(FIRST)));
        doThrow(new ConcurrentLineServiceDayUpdateException("changed")).doNothing().when(lineServiceDayPort).save(any());

        synchronizeWith(SECOND);

        verify(lineServiceDayPort, times(2)).findById(C5_ON_MONDAY);
        verify(lineServiceDayPort, times(2)).save(any());
    }

    @Test
    void shouldGiveUpWhenItIsChangedAgain() {
        when(lineServiceDayPort.findById(C5_ON_MONDAY)).thenAnswer(call -> Optional.of(stored(FIRST)));
        doThrow(new ConcurrentLineServiceDayUpdateException("changed")).when(lineServiceDayPort).save(any());

        assertThatThrownBy(() -> synchronizeWith(SECOND)).isInstanceOf(ConcurrentLineServiceDayUpdateException.class);

        verify(lineServiceDayPort, times(2)).save(any());
    }
}
