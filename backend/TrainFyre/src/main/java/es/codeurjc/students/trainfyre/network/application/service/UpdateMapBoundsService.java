package es.codeurjc.students.trainfyre.network.application.service;

import es.codeurjc.students.trainfyre.network.application.port.in.UpdateMapBoundsUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.command.UpdateMapBoundsCommand;
import es.codeurjc.students.trainfyre.network.application.port.out.TransportMapPort;
import es.codeurjc.students.trainfyre.network.domain.TransportMap;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class UpdateMapBoundsService implements UpdateMapBoundsUseCase {

    private final TransportMapPort transportMapPort;
    private final MapResolver mapResolver;

    @CommandHandler
    @Override
    public Void execute(UpdateMapBoundsCommand input) {
        TransportMap map = mapResolver.require(input.map());

        map.updateBounds(input.bounds(), input.now());

        transportMapPort.save(map);

        return null;
    }
}
