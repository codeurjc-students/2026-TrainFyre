package es.codeurjc.students.trainfyre.statistics.application;

import org.mockito.InOrder;
import es.codeurjc.students.trainfyre.common.domain.Occurrence;
import es.codeurjc.students.trainfyre.statistics.domain.event.IncidenceChanged;
import es.codeurjc.students.trainfyre.statistics.application.port.out.IncidenceChangePublisherPort;
import es.codeurjc.students.trainfyre.statistics.IncidenceTestBuilder;
import es.codeurjc.students.trainfyre.statistics.application.port.in.CreateIncidenceUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.CreateIncidenceCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.out.IncidencePort;
import es.codeurjc.students.trainfyre.statistics.application.service.CreateIncidenceService;
import es.codeurjc.students.trainfyre.statistics.domain.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class CreateIncidenceServiceTest {

    @Mock
    private IncidencePort incidencePort;
    @Mock
    private IncidenceChangePublisherPort changePublisher;
    private CreateIncidenceUseCase createIncidenceUseCase;

    private final AffectedNetwork affectedNetwork = IncidenceTestBuilder.generateDefaultAffectedNetwork();
    private final Occurrence occurrence = IncidenceTestBuilder.generateDefaultOccurrence();
    private final Description description = IncidenceTestBuilder.generateDefaultDescription();
    private final Classification classification = IncidenceTestBuilder.generateDefaultClassification();
    private final CreateIncidenceCommand createIncidenceCommand = new CreateIncidenceCommand(affectedNetwork, occurrence, description, classification);

    @BeforeEach
    void setUp(){
        createIncidenceUseCase = new CreateIncidenceService(incidencePort, changePublisher);
    }

    @Test
    void shouldCreateAndSaveAnIncidence() {

        UUID uuid = createIncidenceUseCase.execute(createIncidenceCommand);

        ArgumentCaptor<Incidence> captor = ArgumentCaptor.forClass(Incidence.class);

        verify(incidencePort).save(captor.capture());

        Incidence savedIncidence = captor.getValue();

        assertThat(uuid).isEqualTo(savedIncidence.getId());
        assertThat(savedIncidence.getAffectedNetwork()).isEqualTo(affectedNetwork);
        assertThat(savedIncidence.getOccurrence()).isEqualTo(occurrence);
        assertThat(savedIncidence.getDescription()).isEqualTo(description);
        assertThat(savedIncidence.getClassification()).isEqualTo(classification);
        assertThat(savedIncidence.getExternalId()).isNull();

    }

    @Test
    void shouldSaveTheExternalIdOfTheCommand() {

        createIncidenceUseCase.execute(new CreateIncidenceCommand(affectedNetwork, occurrence, description, classification, "ext-9"));

        ArgumentCaptor<Incidence> captor = ArgumentCaptor.forClass(Incidence.class);

        verify(incidencePort).save(captor.capture());

        assertThat(captor.getValue().getExternalId()).isEqualTo("ext-9");

    }

    @Test
    void shouldTellTheOtherModulesAboutTheNewIncidenceOnceSaved() {
        createIncidenceUseCase.execute(createIncidenceCommand);

        ArgumentCaptor<Incidence> captor = ArgumentCaptor.forClass(Incidence.class);
        InOrder order = inOrder(incidencePort, changePublisher);
        order.verify(incidencePort).save(captor.capture());
        order.verify(changePublisher).publish(IncidenceChanged.of(captor.getValue()));
    }

}
