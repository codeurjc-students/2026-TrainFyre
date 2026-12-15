package es.codeurjc.students.trainfyre.network.application.service;

import es.codeurjc.students.trainfyre.network.application.port.in.ClearMapBoundsUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.command.ClearMapBoundsCommand;
import es.codeurjc.students.trainfyre.network.application.port.out.TransportMapPort;
import es.codeurjc.students.trainfyre.network.domain.TransportMap;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class ClearMapBoundsService implements ClearMapBoundsUseCase {

    private final TransportMapPort transportMapPort;
    private final MapResolver mapResolver;

    @CommandHandler
    @Override
    public Void execute(ClearMapBoundsCommand input) {
        TransportMap map = mapResolver.require(input.map());

        map.clearBounds(input.now());

        transportMapPort.save(map);

        return null;
    }
}
