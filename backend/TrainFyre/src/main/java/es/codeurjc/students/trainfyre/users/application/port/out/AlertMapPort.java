package es.codeurjc.students.trainfyre.users.application.port.out;

import es.codeurjc.students.trainfyre.users.domain.AlertMap;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

import java.util.Optional;
import java.util.UUID;

/**
 * Where the users module keeps its copy of the maps of the network module.
 */
@SecondaryPort
public interface AlertMapPort {

    /** Keeps {@code map}, replacing the copy with the same map id, if any. */
    void save(AlertMap map);

    /** Forgets the map with that id; nothing happens if there is none. */
    void deleteById(UUID mapId);

    /** The map that the provider identifies with {@code externalId}, if this module has a copy. */
    Optional<AlertMap> findBySource(String provider, String externalId);
}
