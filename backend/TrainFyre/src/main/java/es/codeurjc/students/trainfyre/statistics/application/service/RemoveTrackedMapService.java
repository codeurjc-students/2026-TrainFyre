package es.codeurjc.students.trainfyre.statistics.application.service;

import es.codeurjc.students.trainfyre.statistics.application.port.in.RemoveTrackedMapUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.RemoveTrackedMapCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.out.TrackedMapPort;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class RemoveTrackedMapService implements RemoveTrackedMapUseCase {

    private final TrackedMapPort trackedMapPort;

    @CommandHandler
    @Override
    public Void execute(RemoveTrackedMapCommand input) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
