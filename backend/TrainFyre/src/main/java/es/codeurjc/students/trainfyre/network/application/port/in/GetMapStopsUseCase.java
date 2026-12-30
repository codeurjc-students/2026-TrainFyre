package es.codeurjc.students.trainfyre.network.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.GetMapStopsUseCase.MapStops;
import es.codeurjc.students.trainfyre.network.application.port.in.query.GetMapStopsQuery;
import es.codeurjc.students.trainfyre.network.application.port.in.ref.MapRef;
import es.codeurjc.students.trainfyre.network.domain.Line;
import es.codeurjc.students.trainfyre.network.domain.MapNotFoundException;
import es.codeurjc.students.trainfyre.network.domain.Stop;

import java.util.List;

/**
 * Returns the stops of the map identified by a {@link MapRef} and its lines, which say where each one stops.
 *
 * @throws MapNotFoundException if no map matches the reference
 */
public interface GetMapStopsUseCase extends UseCase<GetMapStopsQuery, MapStops> {

    /** Both in no particular order. */
    record MapStops(List<Line> lines, List<Stop> stops) {
    }
}
