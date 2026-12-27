package es.codeurjc.students.trainfyre.statistics.application.service;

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

/**
 * An incidence of a provider is dismissed instead of deleted, because its next report would create it again. Deleting one
 * that does not exist, or is already dismissed, does nothing.
 */
@Service
@AllArgsConstructor
public class DeleteIncidenceService implements DeleteIncidenceUseCase {

    private final IncidencePort incidencePort;

    @CommandHandler
    @Override
    public Void execute(DeleteIncidenceCommand input) {
        try {
            dismissOrDelete(input.id());
        } catch (ConcurrentIncidenceUpdateException conflict) {
            // A report changed it at the same time: read it again and dismiss it, once.
            dismissOrDelete(input.id());
        }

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
