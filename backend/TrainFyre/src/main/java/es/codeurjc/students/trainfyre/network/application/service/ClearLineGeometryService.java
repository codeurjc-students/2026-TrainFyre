package es.codeurjc.students.trainfyre.network.application.service;

import es.codeurjc.students.trainfyre.network.application.port.in.ClearLineGeometryUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.command.ClearLineGeometryCommand;
import es.codeurjc.students.trainfyre.network.application.port.out.TransportMapPort;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class ClearLineGeometryService implements ClearLineGeometryUseCase {

    private final TransportMapPort transportMapPort;
    private final MapResolver mapResolver;

    @CommandHandler
    @Override
    public Void execute(ClearLineGeometryCommand input) {
        throw new UnsupportedOperationException();
    }
}
