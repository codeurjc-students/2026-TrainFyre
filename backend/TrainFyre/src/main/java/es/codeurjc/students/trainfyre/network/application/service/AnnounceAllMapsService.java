package es.codeurjc.students.trainfyre.network.application.service;

import es.codeurjc.students.trainfyre.common.Pageable;
import es.codeurjc.students.trainfyre.common.SliceResponse;
import es.codeurjc.students.trainfyre.network.application.port.in.AnnounceAllMapsUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.command.AnnounceAllMapsCommand;
import es.codeurjc.students.trainfyre.network.application.port.out.TransportMapPort;
import es.codeurjc.students.trainfyre.network.domain.TransportMap;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

/**
 * Reads the stored maps by slices and announces each one, so a module that keeps a copy of the network knows the
 * maps that were already stored before it started, even if no report touches them again.
 */
@Service
@AllArgsConstructor
public class AnnounceAllMapsService implements AnnounceAllMapsUseCase {

    private static final int SLICE_SIZE = 50;

    private final TransportMapPort transportMapPort;
    private final MapChangeAnnouncer mapChangeAnnouncer;

    @CommandHandler
    @Override
    public Integer execute(AnnounceAllMapsCommand input) {
        int announced = 0;
        int page = 0;
        SliceResponse<TransportMap> slice;

        do {
            slice = transportMapPort.findSlice(new Pageable(page++, SLICE_SIZE));
            slice.content().forEach(mapChangeAnnouncer::announceChangeOf);
            announced += slice.content().size();
        } while (slice.hasNext());

        return announced;
    }
}
