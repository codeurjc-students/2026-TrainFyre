package es.codeurjc.students.trainfyre.network.application.service;

import es.codeurjc.students.trainfyre.network.application.port.out.MapChangePublisherPort;
import es.codeurjc.students.trainfyre.network.application.port.out.TransportMapPort;
import es.codeurjc.students.trainfyre.network.domain.DataSource;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@AllArgsConstructor
public class MapChangeAnnouncer {

    private final TransportMapPort transportMapPort;
    private final MapChangePublisherPort mapChangePublisherPort;

    public void announceChangeOf(UUID mapId) {
        throw new UnsupportedOperationException("not implemented yet");
    }

    public void announceChangeOf(DataSource source) {
        throw new UnsupportedOperationException("not implemented yet");
    }

    public void announceRemovalOf(UUID mapId) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
