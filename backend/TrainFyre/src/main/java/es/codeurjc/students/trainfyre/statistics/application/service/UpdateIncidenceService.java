package es.codeurjc.students.trainfyre.statistics.application.service;

import es.codeurjc.students.trainfyre.statistics.application.port.in.UpdateIncidenceUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.UpdateIncidenceCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.out.IncidenceChangePublisherPort;
import es.codeurjc.students.trainfyre.statistics.application.port.out.IncidencePort;
import es.codeurjc.students.trainfyre.statistics.domain.Incidence;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

import static java.util.Objects.requireNonNullElse;

@Service
@AllArgsConstructor
public class UpdateIncidenceService implements UpdateIncidenceUseCase {

    private final IncidencePort incidencePort;
    private final IncidenceChangePublisherPort changePublisher;

    @CommandHandler
    @Override
    public Void execute(UpdateIncidenceCommand input) {
        Incidence incidence = incidencePort.findById(input.uuid(), Incidence.class);

        // The parts that the command does not change keep their current value, so the domain validates them together.
        incidence.changeDetails(
                requireNonNullElse(input.changeAffectedNetwork(), incidence.getAffectedNetwork()),
                requireNonNullElse(input.changeOccurrence(), incidence.getOccurrence()),
                requireNonNullElse(input.changeDescription(), incidence.getDescription()),
                requireNonNullElse(input.changeClassification(), incidence.getClassification())
        );

        incidencePort.save(incidence);

        return null;
    }
}
