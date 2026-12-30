package es.codeurjc.students.trainfyre.network.application.port.out;

import es.codeurjc.students.trainfyre.network.domain.MapId;
import es.codeurjc.students.trainfyre.network.domain.Stop;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

import java.util.Collection;
import java.util.List;

/**
 * The stops of each map. They are apart from it because there may be thousands, and they are deleted with it.
 */
@SecondaryPort
public interface StopPort {

    /** The stops of the map in no particular order, or none if it has no stops or does not exist. */
    List<Stop> findAllOf(MapId mapId);

    /** Makes these the only stops of a map that is already saved. */
    void replaceAllOf(MapId mapId, Collection<Stop> stops);
}
