package es.codeurjc.students.trainfyre.statistics.application.service;

import es.codeurjc.students.trainfyre.statistics.application.port.in.SynchronizeTrackedMapUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.SynchronizeTrackedMapCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.out.TrackedMapPort;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class SynchronizeTrackedMapService implements SynchronizeTrackedMapUseCase {

    private final TrackedMapPort trackedMapPort;

    @CommandHandler
    @Override
    public Void execute(SynchronizeTrackedMapCommand input) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
