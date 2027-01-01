package es.codeurjc.students.trainfyre.network.application.service;

import es.codeurjc.students.trainfyre.common.SliceResponse;
import es.codeurjc.students.trainfyre.network.application.port.in.GetAllTransportMapsSlicedUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.query.GetAllTransportMapsSlicedQuery;
import es.codeurjc.students.trainfyre.network.application.port.out.TransportMapPort;
import es.codeurjc.students.trainfyre.network.domain.TransportMap;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class GetAllTransportMapsSlicedService implements GetAllTransportMapsSlicedUseCase {

    private final TransportMapPort transportMapPort;

    @Override
    public SliceResponse<TransportMap> execute(GetAllTransportMapsSlicedQuery input) {
        return input.lines().isEmpty()
                ? transportMapPort.findSlice(input.pageable())
                : transportMapPort.findSliceWithAnyOf(input.lines(), input.pageable());
    }
}
