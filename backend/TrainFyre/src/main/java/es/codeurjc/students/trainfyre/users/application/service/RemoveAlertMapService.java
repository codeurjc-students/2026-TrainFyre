package es.codeurjc.students.trainfyre.users.application.service;

import es.codeurjc.students.trainfyre.users.application.port.in.RemoveAlertMapUseCase;
import es.codeurjc.students.trainfyre.users.application.port.out.AlertMapPort;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@AllArgsConstructor
public class RemoveAlertMapService implements RemoveAlertMapUseCase {

    private final AlertMapPort alertMapPort;

    @CommandHandler
    @Override
    public Void execute(UUID mapId) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
