package es.codeurjc.students.trainfyre.network.application.port.in.query;

import es.codeurjc.students.trainfyre.common.Pageable;
import es.codeurjc.students.trainfyre.network.domain.LineId;
import org.jmolecules.architecture.cqrs.QueryModel;

import java.util.Objects;
import java.util.Set;

/**
 * @param lines the maps asked for are the ones with any of these lines; if it is empty, all of them
 */
@QueryModel
public record GetAllTransportMapsSlicedQuery(Pageable pageable, Set<LineId> lines) {

    public GetAllTransportMapsSlicedQuery {
        Objects.requireNonNull(pageable, "pageable should not be null");
        lines = Set.copyOf(Objects.requireNonNull(lines, "lines should not be null"));
    }
}
