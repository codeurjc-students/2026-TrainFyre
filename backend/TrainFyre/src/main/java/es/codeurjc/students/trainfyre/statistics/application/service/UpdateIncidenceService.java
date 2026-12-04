package es.codeurjc.students.trainfyre.statistics.application.service;

import es.codeurjc.students.trainfyre.statistics.application.port.in.UpdateIncidenceUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.UpdateIncidenceCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.out.IncidencePort;
import es.codeurjc.students.trainfyre.statistics.domain.*;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@AllArgsConstructor
public class UpdateIncidenceService implements UpdateIncidenceUseCase  {

    private final IncidencePort incidencePort;

    @CommandHandler
    @Override
    public Void execute(UpdateIncidenceCommand input) {

        Incidence incidence = incidencePort.findById(input.uuid(), Incidence.class);

        AffectedNetwork affectedNetwork = input.changeAffectedNetwork() != null ? input.changeAffectedNetwork() : incidence.getAffectedNetwork();
        Occurrence occurrence = input.changeOccurrence() != null ? input.changeOccurrence() : incidence.getOccurrence();
        Description description = input.changeDescription() != null ? input.changeDescription() : incidence.getDescription();
        Classification classification = input.changeClassification() != null ? input.changeClassification() : incidence.getClassification();

        incidence.changeDetails(affectedNetwork, occurrence, description, classification);

        incidencePort.save(incidence);

        return null;
    }


}
