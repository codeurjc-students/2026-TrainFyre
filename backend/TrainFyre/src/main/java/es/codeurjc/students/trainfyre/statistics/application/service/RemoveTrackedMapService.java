package es.codeurjc.students.trainfyre.statistics.application.service;

import es.codeurjc.students.trainfyre.statistics.application.port.in.RemoveTrackedMapUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.RemoveTrackedMapCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.out.TrackedMapPort;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

/**
 * Stops statistics from being generated for a map that no longer exists in the network. The map is kept as removed,
 * and the statistics already stored for it are not touched. An unknown map is ignored.
 */
@Service
@AllArgsConstructor
public class RemoveTrackedMapService implements RemoveTrackedMapUseCase {

    private final TrackedMapPort trackedMapPort;

    @CommandHandler
    @Override
    public Void execute(RemoveTrackedMapCommand input) {
        trackedMapPort.findById(input.mapId())
                .ifPresent(map -> trackedMapPort.save(map.removed()));

        return null;
    }
}
