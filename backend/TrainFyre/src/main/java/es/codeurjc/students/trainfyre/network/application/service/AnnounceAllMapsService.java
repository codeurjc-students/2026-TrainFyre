package es.codeurjc.students.trainfyre.network.application.service;

import es.codeurjc.students.trainfyre.network.application.port.in.AnnounceAllMapsUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.command.AnnounceAllMapsCommand;
import es.codeurjc.students.trainfyre.network.application.port.out.TransportMapPort;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class AnnounceAllMapsService implements AnnounceAllMapsUseCase {

    private final TransportMapPort transportMapPort;
    private final MapChangeAnnouncer mapChangeAnnouncer;

    @CommandHandler
    @Override
    public Integer execute(AnnounceAllMapsCommand input) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
