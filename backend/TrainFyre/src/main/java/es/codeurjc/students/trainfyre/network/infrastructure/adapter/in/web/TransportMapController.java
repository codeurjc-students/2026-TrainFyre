package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web;

import es.codeurjc.students.trainfyre.common.SliceResponse;
import es.codeurjc.students.trainfyre.network.application.port.in.CreateTransportMapUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.DeleteTransportMapUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.GetAllTransportMapsSlicedUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.GetTransportMapUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.UpdateTransportMapUseCase;
import es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.request.CreateTransportMapRequest;
import es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.request.MapMetadataRequest;
import es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.response.TransportMapResponse;
import es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.response.TransportMapSummaryResponse;
import lombok.RequiredArgsConstructor;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.util.UUID;

@RequiredArgsConstructor
@PrimaryAdapter
@RestController
@RequestMapping("/api/v2/maps")
public class TransportMapController {

    static final String BY_ID = "/{mapId}";
    static final String BY_SOURCE = "/sources/{provider}/{externalId}";

    private final CreateTransportMapUseCase createTransportMapUseCase;
    private final GetTransportMapUseCase getTransportMapUseCase;
    private final GetAllTransportMapsSlicedUseCase getAllTransportMapsSlicedUseCase;
    private final UpdateTransportMapUseCase updateTransportMapUseCase;
    private final DeleteTransportMapUseCase deleteTransportMapUseCase;
    private final Clock clock;

    @PostMapping
    public ResponseEntity<UUID> createMap(@RequestBody CreateTransportMapRequest request) {
        throw new UnsupportedOperationException();
    }

    @GetMapping
    public SliceResponse<TransportMapSummaryResponse> getMaps(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        throw new UnsupportedOperationException();
    }

    @GetMapping({BY_ID, BY_SOURCE})
    public TransportMapResponse getMap(
            @PathVariable(required = false) UUID mapId,
            @PathVariable(required = false) String provider,
            @PathVariable(required = false) String externalId) {
        throw new UnsupportedOperationException();
    }

    @PutMapping({BY_ID, BY_SOURCE})
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateMap(
            @PathVariable(required = false) UUID mapId,
            @PathVariable(required = false) String provider,
            @PathVariable(required = false) String externalId,
            @RequestBody MapMetadataRequest request) {
        throw new UnsupportedOperationException();
    }

    @DeleteMapping({BY_ID, BY_SOURCE})
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMap(
            @PathVariable(required = false) UUID mapId,
            @PathVariable(required = false) String provider,
            @PathVariable(required = false) String externalId) {
        throw new UnsupportedOperationException();
    }
}
