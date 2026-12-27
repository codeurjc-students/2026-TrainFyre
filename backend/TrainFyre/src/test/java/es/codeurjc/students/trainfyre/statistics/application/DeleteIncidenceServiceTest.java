package es.codeurjc.students.trainfyre.statistics.application;

import es.codeurjc.students.trainfyre.statistics.application.port.in.DeleteIncidenceUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.DeleteIncidenceCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.out.IncidencePort;
import es.codeurjc.students.trainfyre.statistics.application.service.DeleteIncidenceService;
import es.codeurjc.students.trainfyre.statistics.domain.ConcurrentIncidenceUpdateException;
import es.codeurjc.students.trainfyre.statistics.domain.Incidence;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.NoSuchElementException;
import java.util.UUID;

import static es.codeurjc.students.trainfyre.statistics.IncidenceTestBuilder.anIncidence;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeleteIncidenceServiceTest {

    private static final UUID ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final DeleteIncidenceCommand COMMAND = new DeleteIncidenceCommand(ID);

    @Mock
    private IncidencePort incidencePort;
    private DeleteIncidenceUseCase deleteIncidenceUseCase;

    @BeforeEach
    void setUp() {
        deleteIncidenceUseCase = new DeleteIncidenceService(incidencePort);
    }

    private static Incidence reportedByAProvider() {
        return anIncidence().withExternalId("ext-1").withVersion(3L).build();
    }

    @Test
    void shouldDeleteAnIncidenceWithoutExternalIdBecauseNobodyReportsItAgain() {
        when(incidencePort.findById(ID, Incidence.class)).thenReturn(anIncidence().build());

        deleteIncidenceUseCase.execute(COMMAND);

        verify(incidencePort).delete(ID);
        verify(incidencePort, never()).save(any());
    }

    @Test
    void shouldDismissAnIncidenceOfAProviderSoTheNextReportDoesNotCreateItAgain() {
        Incidence incidence = reportedByAProvider();
        when(incidencePort.findById(ID, Incidence.class)).thenReturn(incidence);

        deleteIncidenceUseCase.execute(COMMAND);

        assertThat(incidence.isDismissed()).isTrue();
        verify(incidencePort).save(incidence);
        verify(incidencePort, never()).delete(any());
    }

    @Test
    void shouldDoNothingWhenTheIncidenceDoesNotExistOrIsAlreadyDismissed() {
        when(incidencePort.findById(ID, Incidence.class)).thenThrow(new NoSuchElementException("not found"));

        deleteIncidenceUseCase.execute(COMMAND);

        verify(incidencePort, never()).save(any());
        verify(incidencePort, never()).delete(any());
    }

    @Test
    void shouldReadItAgainAndDismissItWhenAReportChangedItAtTheSameTime() {
        Incidence loaded = reportedByAProvider();
        Incidence reloaded = reportedByAProvider();
        when(incidencePort.findById(ID, Incidence.class)).thenReturn(loaded, reloaded);
        doThrow(new ConcurrentIncidenceUpdateException("changed")).when(incidencePort).save(loaded);
        doNothing().when(incidencePort).save(reloaded);

        deleteIncidenceUseCase.execute(COMMAND);

        assertThat(reloaded.isDismissed()).isTrue();
        verify(incidencePort).save(reloaded);
    }

    @Test
    void shouldLetTheConflictReachTheCallerWhenItHappensAgainAfterTheRetry() {
        ConcurrentIncidenceUpdateException conflict = new ConcurrentIncidenceUpdateException("changed");
        when(incidencePort.findById(ID, Incidence.class)).thenReturn(reportedByAProvider(), reportedByAProvider());
        doThrow(conflict).when(incidencePort).save(any());

        assertThatThrownBy(() -> deleteIncidenceUseCase.execute(COMMAND)).isSameAs(conflict);
    }
}
