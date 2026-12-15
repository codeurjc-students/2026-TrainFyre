package es.codeurjc.students.trainfyre.network.application.service;

import es.codeurjc.students.trainfyre.network.application.port.in.ref.LineRef;
import es.codeurjc.students.trainfyre.network.domain.LineId;
import es.codeurjc.students.trainfyre.network.application.port.in.ClearLineGeometryUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.command.ClearLineGeometryCommand;
import es.codeurjc.students.trainfyre.network.application.port.out.TransportMapPort;
import es.codeurjc.students.trainfyre.network.domain.TransportMap;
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
        TransportMap map = mapResolver.require(input.map());

        switch (input.line()) {
            case LineRef.ById(LineId id) -> map.clearLineGeometry(id, input.now());
            case LineRef.ByExternalId(String externalId) -> map.clearLineGeometry(externalId, input.now());
        }

        transportMapPort.save(map);

        return null;
    }
}
