package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.network.application.port.in.GetMapStopsUseCase.MapStops;

import java.util.List;

/** The stops of a map and where each of its lines stops, which refers to them by their external id. */
public record MapStopsResponse(List<StopResponse> stops, List<LineStopsResponse> lines) {

    public static MapStopsResponse from(MapStops map) {
        return new MapStopsResponse(StopResponse.fromAll(map.stops()), LineStopsResponse.fromAll(map.lines()));
    }
}
