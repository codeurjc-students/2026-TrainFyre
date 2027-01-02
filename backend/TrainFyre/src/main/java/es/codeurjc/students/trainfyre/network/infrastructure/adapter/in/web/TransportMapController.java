package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web;

import es.codeurjc.students.trainfyre.common.Pageable;
import es.codeurjc.students.trainfyre.common.SliceResponse;
import es.codeurjc.students.trainfyre.network.application.port.in.CreateTransportMapUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.DeleteTransportMapUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.GetAllTransportMapsSlicedUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.GetTransportMapUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.ClearMapBoundsUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.UpdateMapBoundsUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.UpdateTransportMapUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.command.ClearMapBoundsCommand;
import es.codeurjc.students.trainfyre.network.application.port.in.command.DeleteTransportMapCommand;
import es.codeurjc.students.trainfyre.network.application.port.in.command.UpdateTransportMapCommand;
import es.codeurjc.students.trainfyre.network.application.port.in.query.GetAllTransportMapsSlicedQuery;
import es.codeurjc.students.trainfyre.network.application.port.in.query.GetTransportMapQuery;
import es.codeurjc.students.trainfyre.network.domain.LineId;
import es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.request.CreateTransportMapRequest;
import es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.request.MapBoundsRequest;
import es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.request.MapMetadataRequest;
import es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.response.LineFeatureCollectionResponse;
import es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.response.TransportMapResponse;
import es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.response.TransportMapSummaryResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;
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
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.time.Clock;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Endpoints of the transport maps. A map is addressed either by its id ({@code /{mapId}}) or by its source
 * ({@code /sources/{provider}/{externalId}}), which are different paths because an external id can look like
 * an id. Reads are public and writes are restricted to administrators by the security configuration.
 */
@RequiredArgsConstructor
@PrimaryAdapter
@RestController
@RequestMapping("/api/v2/maps")
public class TransportMapController {

    static final String BY_ID = "/{mapId}";
    static final String BY_SOURCE = "/sources/{provider}/{externalId}";
    static final String GEOMETRY = "/geometry";
    static final String GEO_JSON = "application/geo+json";

    private static final String BOUNDS = "/bounds";

    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 100;

    private final CreateTransportMapUseCase createTransportMapUseCase;
    private final GetTransportMapUseCase getTransportMapUseCase;
    private final GetAllTransportMapsSlicedUseCase getAllTransportMapsSlicedUseCase;
    private final UpdateTransportMapUseCase updateTransportMapUseCase;
    private final DeleteTransportMapUseCase deleteTransportMapUseCase;
    private final UpdateMapBoundsUseCase updateMapBoundsUseCase;
    private final ClearMapBoundsUseCase clearMapBoundsUseCase;
    private final Clock clock;

    @PostMapping
    public ResponseEntity<UUID> createMap(@Valid @RequestBody CreateTransportMapRequest request) {
        UUID id = createTransportMapUseCase.execute(request.toCommand(now()));

        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri().path("/{id}").build(id);
        return ResponseEntity.created(location).body(id);
    }

    /**
     * @param lineId if there is any, only the maps that have one of these lines
     */
    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public SliceResponse<TransportMapSummaryResponse> getMaps(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "" + DEFAULT_PAGE_SIZE) @Min(1) @Max(MAX_PAGE_SIZE) int size,
            @RequestParam(defaultValue = "") Set<@NotNull Long> lineId) {
        Set<LineId> lines = lineId.stream().map(LineId::new).collect(Collectors.toSet());
        var query = new GetAllTransportMapsSlicedQuery(new Pageable(page, size), lines);

        return TransportMapSummaryResponse.fromSlice(getAllTransportMapsSlicedUseCase.execute(query));
    }

    @GetMapping(value = {BY_ID, BY_SOURCE}, produces = MediaType.APPLICATION_JSON_VALUE)
    public TransportMapResponse getMap(
            @PathVariable(required = false) UUID mapId,
            @PathVariable(required = false) String provider,
            @PathVariable(required = false) String externalId) {
        var query = new GetTransportMapQuery(WebRefs.map(mapId, provider, externalId));

        return TransportMapResponse.from(getTransportMapUseCase.execute(query));
    }

    @PutMapping({BY_ID, BY_SOURCE})
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateMap(
            @PathVariable(required = false) UUID mapId,
            @PathVariable(required = false) String provider,
            @PathVariable(required = false) String externalId,
            @Valid @RequestBody MapMetadataRequest request) {
        updateTransportMapUseCase.execute(new UpdateTransportMapCommand(
                WebRefs.map(mapId, provider, externalId), request.toDomain(), now()));
    }

    @DeleteMapping({BY_ID, BY_SOURCE})
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMap(
            @PathVariable(required = false) UUID mapId,
            @PathVariable(required = false) String provider,
            @PathVariable(required = false) String externalId) {
        deleteTransportMapUseCase.execute(new DeleteTransportMapCommand(WebRefs.map(mapId, provider, externalId)));
    }

    @PutMapping({BY_ID + BOUNDS, BY_SOURCE + BOUNDS})
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateBounds(
            @PathVariable(required = false) UUID mapId,
            @PathVariable(required = false) String provider,
            @PathVariable(required = false) String externalId,
            @Valid @RequestBody MapBoundsRequest request) {
        updateMapBoundsUseCase.execute(request.toCommand(WebRefs.map(mapId, provider, externalId), now()));
    }

    @DeleteMapping({BY_ID + BOUNDS, BY_SOURCE + BOUNDS})
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void clearBounds(
            @PathVariable(required = false) UUID mapId,
            @PathVariable(required = false) String provider,
            @PathVariable(required = false) String externalId) {
        clearMapBoundsUseCase.execute(new ClearMapBoundsCommand(WebRefs.map(mapId, provider, externalId), now()));
    }

    @GetMapping(value = {BY_ID + GEOMETRY, BY_SOURCE + GEOMETRY}, produces = GEO_JSON)
    public LineFeatureCollectionResponse getGeometry(
            @PathVariable(required = false) UUID mapId,
            @PathVariable(required = false) String provider,
            @PathVariable(required = false) String externalId) {
        var query = new GetTransportMapQuery(WebRefs.map(mapId, provider, externalId));

        return LineFeatureCollectionResponse.from(getTransportMapUseCase.execute(query).lines());
    }

    private Instant now() {
        return Instant.now(clock);
    }
}
