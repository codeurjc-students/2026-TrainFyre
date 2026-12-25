package es.codeurjc.students.trainfyre.statistics.application;

import org.mockito.InOrder;
import es.codeurjc.students.trainfyre.common.domain.Occurrence;
import es.codeurjc.students.trainfyre.statistics.domain.event.IncidenceChanged;
import es.codeurjc.students.trainfyre.statistics.application.port.out.IncidenceChangePublisherPort;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.UpdateIncidenceCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.out.IncidencePort;
import es.codeurjc.students.trainfyre.statistics.application.service.UpdateIncidenceService;
import es.codeurjc.students.trainfyre.statistics.domain.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.statistics.IncidenceTestBuilder.anIncidence;
import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UpdateIncidenceServiceTest {

    @Mock
    private IncidencePort incidencePort;
    @Mock
    private IncidenceChangePublisherPort changePublisher;
    private UpdateIncidenceService updateIncidenceService;
    private Incidence reference;

    @BeforeEach
    void setUp() {
        updateIncidenceService = new UpdateIncidenceService(incidencePort, changePublisher);
        reference = anIncidence().build();
    }

    static Stream<Arguments> updateCases() {
        AffectedNetwork network = new AffectedNetwork("renfe", "map-3", List.of("line-1"));
        Occurrence occurrence =
                new Occurrence(ZonedDateTime.now(), Duration.ofMinutes(50));
        Description description =
                new Description("New Description", "This is the new description!!!");
        Classification classification =
                new Classification(Severity.CRITICAL, Cause.TECHNICAL_PROBLEM);

        return Stream.of(
                Arguments.of("network",
                        (Function<UUID, UpdateIncidenceCommand>) id ->
                                new UpdateIncidenceCommand(id, network, null, null, null),
                        (Function<Incidence, Object>) Incidence::getAffectedNetwork,
                        network),
                Arguments.of("occurrence",
                        (Function<UUID, UpdateIncidenceCommand>) id ->
                                new UpdateIncidenceCommand(id, null, occurrence, null, null),
                        (Function<Incidence, Object>) Incidence::getOccurrence,
                        occurrence),
                Arguments.of("description",
                        (Function<UUID, UpdateIncidenceCommand>) id ->
                                new UpdateIncidenceCommand(id, null, null, description, null),
                        (Function<Incidence, Object>) Incidence::getDescription,
                        description),
                Arguments.of("classification",
                        (Function<UUID, UpdateIncidenceCommand>) id ->
                                new UpdateIncidenceCommand(id, null, null, null, classification),
                        (Function<Incidence, Object>) Incidence::getClassification,
                        classification)
        );
    }

    @ParameterizedTest(name = "should allow changing {0}")
    @MethodSource("updateCases")
    void shouldAllowToUpdateAndSaveAnIncidence(String name, Function<UUID, UpdateIncidenceCommand> commandFactory, Function<Incidence, Object> updatedField, Object expectedValue) {

        UpdateIncidenceCommand command = commandFactory.apply(reference.getId());

        when(incidencePort.findById(command.uuid(), Incidence.class)).thenReturn(reference);

        updateIncidenceService.execute(command);

        ArgumentCaptor<Incidence> captor = ArgumentCaptor.forClass(Incidence.class);
        verify(incidencePort).findById(command.uuid(), Incidence.class);
        verify(incidencePort).save(captor.capture());

        Incidence savedIncidence = captor.getValue();
        assertThat(savedIncidence.getId()).isEqualTo(reference.getId());
        assertThat(updatedField.apply(savedIncidence)).isEqualTo(expectedValue);
    }

    @Test
    void shouldChangeOccurrenceAndClassificationTogether() {
        Occurrence occurrence = new Occurrence(ZonedDateTime.parse("2026-02-02T08:00:00Z"), Duration.ofDays(3));
        Classification classification = new Classification(Severity.INFORMATIONAL, Cause.MAINTENANCE);
        when(incidencePort.findById(reference.getId(), Incidence.class)).thenReturn(reference);

        updateIncidenceService.execute(new UpdateIncidenceCommand(reference.getId(), null, occurrence, null, classification));

        ArgumentCaptor<Incidence> captor = ArgumentCaptor.forClass(Incidence.class);
        verify(incidencePort).save(captor.capture());
        assertThat(captor.getValue().getOccurrence()).isEqualTo(occurrence);
        assertThat(captor.getValue().getClassification()).isEqualTo(classification);
    }

    @Test
    void shouldKeepTheOtherPartsWhenOnlyOnePartIsChanged() {
        Description description = new Description("New Description", "This is the new description!!!");
        when(incidencePort.findById(reference.getId(), Incidence.class)).thenReturn(reference);
        IncidenceDetails before = reference.getIncidenceDetails();

        updateIncidenceService.execute(new UpdateIncidenceCommand(reference.getId(), null, null, description, null));

        ArgumentCaptor<Incidence> captor = ArgumentCaptor.forClass(Incidence.class);
        verify(incidencePort).save(captor.capture());
        IncidenceDetails saved = captor.getValue().getIncidenceDetails();
        assertThat(saved.description()).isEqualTo(description);
        assertThat(saved.affectedNetwork()).isEqualTo(before.affectedNetwork());
        assertThat(saved.occurrence()).isEqualTo(before.occurrence());
        assertThat(saved.classification()).isEqualTo(before.classification());
        assertThat(saved.externalId()).isEqualTo(before.externalId());
    }

    @Test
    void shouldPublishARealChangeWithTheNextRevision() {
        Incidence stored = anIncidence().withVersion(9L).withRevision(2L).build();
        when(incidencePort.findById(stored.getId(), Incidence.class)).thenReturn(stored);

        updateIncidenceService.execute(new UpdateIncidenceCommand(stored.getId(), null, null,
                new Description("Otra avería", "Otro resumen"), null));

        InOrder order = inOrder(incidencePort, changePublisher);
        order.verify(incidencePort).save(stored);
        order.verify(changePublisher).publish(IncidenceChanged.of(stored));
        assertThat(IncidenceChanged.of(stored).revision()).isEqualTo(3L);
    }

    @Test
    void shouldNotPublishAnythingWhenTheUpdateChangesNothing() {
        Incidence stored = anIncidence().withVersion(2L).build();
        when(incidencePort.findById(stored.getId(), Incidence.class)).thenReturn(stored);

        updateIncidenceService.execute(new UpdateIncidenceCommand(stored.getId(), null, null,
                stored.getDescription(), null));

        verifyNoInteractions(changePublisher);
    }

}
