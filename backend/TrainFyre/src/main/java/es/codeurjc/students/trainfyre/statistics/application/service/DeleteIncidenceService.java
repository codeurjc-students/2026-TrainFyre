package es.codeurjc.students.trainfyre.statistics.application.service;

import es.codeurjc.students.trainfyre.common.RetryOnce;
import es.codeurjc.students.trainfyre.statistics.application.port.in.DeleteIncidenceUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.DeleteIncidenceCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.out.IncidencePort;
import es.codeurjc.students.trainfyre.statistics.domain.ConcurrentIncidenceUpdateException;
import es.codeurjc.students.trainfyre.statistics.domain.Incidence;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

@Service
@AllArgsConstructor
public class DeleteIncidenceService implements DeleteIncidenceUseCase {

    private final IncidencePort incidencePort;

    @CommandHandler
    @Override
    public Void execute(DeleteIncidenceCommand input) {
        // A report can change it at the same time.
        RetryOnce.on(() -> dismissOrDelete(input.id()), ConcurrentIncidenceUpdateException.class);
        return null;
    }

    private void dismissOrDelete(UUID id) {
        find(id).ifPresent(incidence -> {
            if (incidence.getExternalId() == null) {
                incidencePort.delete(id);
            } else {
                incidence.dismiss();
                incidencePort.save(incidence);
            }
        });
    }

    private Optional<Incidence> find(UUID id) {
        try {
            return Optional.of(incidencePort.findById(id, Incidence.class));
        } catch (NoSuchElementException unknown) {
            return Optional.empty();
        }
    }
}
