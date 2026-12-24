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

    private static final ZonedDateTime START = ZonedDateTime.parse("2026-02-02T08:00:00Z");
    private static final Occurrence INSTANTANEOUS = new Occurrence(START, Duration.ZERO);
    private static final Occurrence LASTING = new Occurrence(START, Duration.ofMinutes(30));
    private static final Classification INFORMATIONAL = new Classification(Severity.INFORMATIONAL, Cause.MAINTENANCE);
    private static final Classification SERIOUS = new Classification(Severity.CRITICAL, Cause.STRIKE);

    static Stream<Arguments> switchesBetweenInformationalAndLasting() {
        return Stream.of(
                Arguments.of("informational without duration to serious with duration", INFORMATIONAL, INSTANTANEOUS, SERIOUS, LASTING),
                Arguments.of("serious with duration to informational without duration", SERIOUS, LASTING, INFORMATIONAL, INSTANTANEOUS)
        );
    }

    @ParameterizedTest(name = "should change occurrence and classification together: {0}")
    @MethodSource("switchesBetweenInformationalAndLasting")
    void shouldChangeOccurrenceAndClassificationTogetherWhenSwitchingBetweenInformationalAndLasting(
            String scenario, Classification from, Occurrence fromOccurrence, Classification to, Occurrence toOccurrence) {
        Incidence incidence = anIncidence().withClassification(from).withOccurrence(fromOccurrence).build();
        when(incidencePort.findById(incidence.getId(), Incidence.class)).thenReturn(incidence);

        updateIncidenceService.execute(new UpdateIncidenceCommand(incidence.getId(), null, toOccurrence, null, to));

        ArgumentCaptor<Incidence> captor = ArgumentCaptor.forClass(Incidence.class);
        verify(incidencePort).save(captor.capture());
        assertThat(captor.getValue().getOccurrence()).isEqualTo(toOccurrence);
        assertThat(captor.getValue().getClassification()).isEqualTo(to);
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

    static Stream<Arguments> changesThatBreakTheInformationalRule() {
        return Stream.of(
                Arguments.of("only the classification to informational while it lasts",
                        anIncidence().withClassification(SERIOUS).withOccurrence(LASTING).build(), null, INFORMATIONAL),
                Arguments.of("only the occurrence to a duration while it is informational",
                        anIncidence().withClassification(INFORMATIONAL).withOccurrence(INSTANTANEOUS).build(), LASTING, null)
        );
    }

    @ParameterizedTest(name = "should reject and not save: {0}")
    @MethodSource("changesThatBreakTheInformationalRule")
    void shouldRejectAndNotSaveWhenTheChangeBreaksTheInformationalRule(
            String scenario, Incidence incidence, Occurrence occurrence, Classification classification) {
        when(incidencePort.findById(incidence.getId(), Incidence.class)).thenReturn(incidence);
        UpdateIncidenceCommand command = new UpdateIncidenceCommand(incidence.getId(), null, occurrence, null, classification);

        assertThrows(IllegalArgumentException.class, () -> updateIncidenceService.execute(command));

        verify(incidencePort, never()).save(any(Incidence.class));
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
