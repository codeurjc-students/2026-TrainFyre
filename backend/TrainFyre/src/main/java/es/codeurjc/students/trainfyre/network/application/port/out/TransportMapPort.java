package es.codeurjc.students.trainfyre.network.application.port.out;

import es.codeurjc.students.trainfyre.common.DeletePort;
import es.codeurjc.students.trainfyre.common.EntityPort;
import es.codeurjc.students.trainfyre.common.Pageable;
import es.codeurjc.students.trainfyre.common.SliceResponse;
import es.codeurjc.students.trainfyre.common.SlicedPort;
import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.network.domain.LineId;
import es.codeurjc.students.trainfyre.network.domain.TransportMap;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

import java.util.UUID;
import java.util.Optional;
import java.util.Set;

@SecondaryPort
public interface TransportMapPort extends EntityPort<TransportMap, UUID>, DeletePort<UUID>, SlicedPort<TransportMap> {

    Optional<TransportMap> findBySource(DataSource source);

    /**
     * Finds the slice, like {@link #findSlice(Pageable)}, of the maps that have any of those lines.
     */
    SliceResponse<TransportMap> findSliceWithAnyOf(Set<LineId> lines, Pageable pageable);
}
