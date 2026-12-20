package es.codeurjc.students.trainfyre.statistics.application.port.out;

import es.codeurjc.students.trainfyre.statistics.domain.TrackedMap;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Where statistics keep what they know about the maps of the network.
 */
@SecondaryPort
public interface TrackedMapPort {

    /**
     * Stores the map, replacing the one with the same id if there is one.
     *
     * @throws NullPointerException if {@code map} is {@code null}
     */
    void save(TrackedMap map);

    /**
     * @return the map with the id, active or not, or empty if there is none
     * @throws NullPointerException if {@code mapId} is {@code null}
     */
    Optional<TrackedMap> findById(UUID mapId);

    /**
     * @return the active map that the provider identifies with the external id, or empty if there is none
     * @throws NullPointerException if an argument is {@code null}
     */
    Optional<TrackedMap> findActiveBySource(String provider, String externalId);

    /**
     * @return every active map, in no particular order
     */
    List<TrackedMap> findAllActive();
}
