package es.codeurjc.students.trainfyre.statistics.application.service;

import es.codeurjc.students.trainfyre.statistics.application.port.in.CreateIncidenceUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.CreateIncidenceCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.out.IncidenceChangePublisherPort;
import es.codeurjc.students.trainfyre.statistics.application.port.out.IncidencePort;
import es.codeurjc.students.trainfyre.statistics.domain.Incidence;
import es.codeurjc.students.trainfyre.statistics.domain.IncidenceDetails;
import es.codeurjc.students.trainfyre.statistics.domain.event.IncidenceChanged;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@AllArgsConstructor
public class CreateIncidenceService implements CreateIncidenceUseCase{

    private final IncidencePort incidencePort;
    private final IncidenceChangePublisherPort changePublisher;

    @CommandHandler
    @Override
    public UUID execute(CreateIncidenceCommand input) {

        Incidence incidence = Incidence.createIncidence(new IncidenceDetails(
                input.affectedNetwork(), input.occurrence(), input.description(), input.classification(), input.externalId()));

        incidencePort.save(incidence);
        changePublisher.publish(IncidenceChanged.of(incidence));

        return incidence.getId();

    }

}
