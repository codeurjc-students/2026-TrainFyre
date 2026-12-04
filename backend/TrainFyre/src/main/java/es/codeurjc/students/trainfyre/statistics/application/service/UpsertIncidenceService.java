package es.codeurjc.students.trainfyre.statistics.application.service;

import es.codeurjc.students.trainfyre.common.UpsertResult;
import es.codeurjc.students.trainfyre.statistics.application.port.in.UpsertIncidenceUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.UpsertIncidenceCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.out.IncidencePort;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class UpsertIncidenceService implements UpsertIncidenceUseCase {


    private final IncidencePort incidencePort;


    @CommandHandler
    @Override
    public UpsertResult execute(UpsertIncidenceCommand input) {
        return null;
    }
}
