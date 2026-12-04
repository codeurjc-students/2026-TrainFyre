package es.codeurjc.students.trainfyre.network.application.service;

import es.codeurjc.students.trainfyre.common.UpsertResult;
import es.codeurjc.students.trainfyre.network.application.port.in.UpsertTransportMapUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.command.UpsertTransportMapCommand;
import es.codeurjc.students.trainfyre.network.application.port.out.TransportMapPort;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class UpsertTransportMapService implements UpsertTransportMapUseCase {

    private final TransportMapPort transportMapPort;

    @CommandHandler
    @Override
    public UpsertResult execute(UpsertTransportMapCommand input) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
