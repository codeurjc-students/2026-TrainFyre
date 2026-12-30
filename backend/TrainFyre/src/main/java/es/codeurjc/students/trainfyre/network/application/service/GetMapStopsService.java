package es.codeurjc.students.trainfyre.network.application.service;

import es.codeurjc.students.trainfyre.network.application.port.in.GetMapStopsUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.query.GetMapStopsQuery;
import es.codeurjc.students.trainfyre.network.application.port.out.StopPort;
import es.codeurjc.students.trainfyre.network.domain.TransportMap;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@AllArgsConstructor
public class GetMapStopsService implements GetMapStopsUseCase {

    private final MapResolver mapResolver;
    private final StopPort stopPort;

    @Override
    public MapStops execute(GetMapStopsQuery input) {
        TransportMap map = mapResolver.require(input.map());

        return new MapStops(List.copyOf(map.lines()), stopPort.findAllOf(map.getId()));
    }
}
