package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web;

import es.codeurjc.students.trainfyre.network.application.port.in.GetMapStopsUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.query.GetMapStopsQuery;
import es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.response.MapStopsResponse;
import lombok.RequiredArgsConstructor;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Endpoint of the stops of a map, which is addressed by its id or by its source. They are not in the response of the map
 * because there may be thousands. It is public and only reads: the stops come from the provider of the map.
 */
@RequiredArgsConstructor
@PrimaryAdapter
@RestController
@RequestMapping("/api/v2/maps")
public class MapStopsController {

    private static final String STOPS = "/stops";

    private final GetMapStopsUseCase getMapStopsUseCase;

    @GetMapping(value = {TransportMapController.BY_ID + STOPS, TransportMapController.BY_SOURCE + STOPS},
            produces = MediaType.APPLICATION_JSON_VALUE)
    public MapStopsResponse getStops(
            @PathVariable(required = false) UUID mapId,
            @PathVariable(required = false) String provider,
            @PathVariable(required = false) String externalId) {
        var query = new GetMapStopsQuery(WebRefs.map(mapId, provider, externalId));
        return MapStopsResponse.from(getMapStopsUseCase.execute(query));
    }
}
