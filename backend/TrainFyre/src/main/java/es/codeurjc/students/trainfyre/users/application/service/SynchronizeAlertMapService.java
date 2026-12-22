package es.codeurjc.students.trainfyre.users.application.service;

import es.codeurjc.students.trainfyre.users.application.port.in.SynchronizeAlertMapUseCase;
import es.codeurjc.students.trainfyre.users.application.port.out.AlertMapPort;
import es.codeurjc.students.trainfyre.users.domain.AlertMap;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class SynchronizeAlertMapService implements SynchronizeAlertMapUseCase {

    private final AlertMapPort alertMapPort;

    @CommandHandler
    @Override
    public Void execute(AlertMap map) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
