package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web;

import es.codeurjc.students.trainfyre.network.application.port.in.ClearLineGeometryUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.CreateLineUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.command.ClearLineGeometryCommand;
import es.codeurjc.students.trainfyre.network.domain.LineGeometryNotFoundException;
import es.codeurjc.students.trainfyre.network.application.port.in.DeleteLineUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.GetAllLinesUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.GetLineUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.UpdateLineUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.command.DeleteLineCommand;
import es.codeurjc.students.trainfyre.network.application.port.in.query.GetAllLinesQuery;
import es.codeurjc.students.trainfyre.network.application.port.in.query.GetLineQuery;
import es.codeurjc.students.trainfyre.network.application.port.in.ref.MapRef;
import es.codeurjc.students.trainfyre.network.domain.Line;
import es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.request.LineGeometryRequest;
import es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.request.LineRequest;
import es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.response.LineFeatureResponse;
import es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.request.UpdateLineRequest;
import es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.response.LineResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Endpoints of the lines of a map. The map is addressed by its id or by its source, and the line by its id or
 * by its external id ({@code /lines/external/{lineExternalId}}), as different paths because an external id can
 * look like an id. Reads are public and writes are restricted to administrators by the security configuration.
 */
@RequiredArgsConstructor
@PrimaryAdapter
@RestController
@RequestMapping("/api/v2/maps")
public class LineController {

    private static final String LINES = "/lines";
    private static final String BY_LINE_ID = LINES + "/{lineId}";
    private static final String BY_LINE_EXTERNAL_ID = LINES + "/external/{lineExternalId}";

    private static final String MAP_BY_ID_LINES = TransportMapController.BY_ID + LINES;
    private static final String MAP_BY_SOURCE_LINES = TransportMapController.BY_SOURCE + LINES;
    private static final String MAP_ID_LINE_ID = TransportMapController.BY_ID + BY_LINE_ID;
    private static final String MAP_ID_LINE_EXTERNAL_ID = TransportMapController.BY_ID + BY_LINE_EXTERNAL_ID;
    private static final String SOURCE_LINE_ID = TransportMapController.BY_SOURCE + BY_LINE_ID;
    private static final String SOURCE_LINE_EXTERNAL_ID = TransportMapController.BY_SOURCE + BY_LINE_EXTERNAL_ID;
    private static final String MAP_ID_LINE_ID_GEOMETRY = MAP_ID_LINE_ID + TransportMapController.GEOMETRY;
    private static final String MAP_ID_LINE_EXTERNAL_ID_GEOMETRY = MAP_ID_LINE_EXTERNAL_ID + TransportMapController.GEOMETRY;
    private static final String SOURCE_LINE_ID_GEOMETRY = SOURCE_LINE_ID + TransportMapController.GEOMETRY;
    private static final String SOURCE_LINE_EXTERNAL_ID_GEOMETRY = SOURCE_LINE_EXTERNAL_ID + TransportMapController.GEOMETRY;

    private final CreateLineUseCase createLineUseCase;
    private final GetAllLinesUseCase getAllLinesUseCase;
    private final GetLineUseCase getLineUseCase;
    private final UpdateLineUseCase updateLineUseCase;
    private final DeleteLineUseCase deleteLineUseCase;
    private final ClearLineGeometryUseCase clearLineGeometryUseCase;
    private final Clock clock;

    /**
     * The new line gets its id when the map is persisted, so the response locates it by its external id.
     */
    @PostMapping({MAP_BY_ID_LINES, MAP_BY_SOURCE_LINES})
    public ResponseEntity<Void> createLine(
            @PathVariable(required = false) UUID mapId,
            @PathVariable(required = false) String provider,
            @PathVariable(required = false) String externalId,
            @Valid @RequestBody LineRequest request) {
        MapRef map = WebRefs.map(mapId, provider, externalId);
        var command = request.toCommand(map, now());
        createLineUseCase.execute(command);

        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .pathSegment("external", command.externalId())
                .build()
                .encode()
                .toUri();
        return ResponseEntity.created(location).build();
    }

    @GetMapping(value = {MAP_BY_ID_LINES, MAP_BY_SOURCE_LINES}, produces = MediaType.APPLICATION_JSON_VALUE)
    public List<LineResponse> getLines(
            @PathVariable(required = false) UUID mapId,
            @PathVariable(required = false) String provider,
            @PathVariable(required = false) String externalId) {
        var query = new GetAllLinesQuery(WebRefs.map(mapId, provider, externalId));

        return LineResponse.fromAll(getAllLinesUseCase.execute(query));
    }

    @GetMapping(value = {MAP_ID_LINE_ID, MAP_ID_LINE_EXTERNAL_ID, SOURCE_LINE_ID, SOURCE_LINE_EXTERNAL_ID},
            produces = MediaType.APPLICATION_JSON_VALUE)
    public LineResponse getLine(
            @PathVariable(required = false) UUID mapId,
            @PathVariable(required = false) String provider,
            @PathVariable(required = false) String externalId,
            @PathVariable(required = false) Long lineId,
            @PathVariable(required = false) String lineExternalId) {
        var query = new GetLineQuery(WebRefs.map(mapId, provider, externalId), WebRefs.line(lineId, lineExternalId));

        Line line = getLineUseCase.execute(query);
        return LineResponse.from(line);
    }

    @PatchMapping({MAP_ID_LINE_ID, MAP_ID_LINE_EXTERNAL_ID, SOURCE_LINE_ID, SOURCE_LINE_EXTERNAL_ID})
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateLine(
            @PathVariable(required = false) UUID mapId,
            @PathVariable(required = false) String provider,
            @PathVariable(required = false) String externalId,
            @PathVariable(required = false) Long lineId,
            @PathVariable(required = false) String lineExternalId,
            @Valid @RequestBody UpdateLineRequest request) {
        updateLineUseCase.execute(request.toCommand(
                WebRefs.map(mapId, provider, externalId), WebRefs.line(lineId, lineExternalId), now()));
    }

    @DeleteMapping({MAP_ID_LINE_ID, MAP_ID_LINE_EXTERNAL_ID, SOURCE_LINE_ID, SOURCE_LINE_EXTERNAL_ID})
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteLine(
            @PathVariable(required = false) UUID mapId,
            @PathVariable(required = false) String provider,
            @PathVariable(required = false) String externalId,
            @PathVariable(required = false) Long lineId,
            @PathVariable(required = false) String lineExternalId) {
        deleteLineUseCase.execute(new DeleteLineCommand(
                WebRefs.map(mapId, provider, externalId), WebRefs.line(lineId, lineExternalId), now()));
    }

    @GetMapping(value = {MAP_ID_LINE_ID_GEOMETRY, MAP_ID_LINE_EXTERNAL_ID_GEOMETRY, SOURCE_LINE_ID_GEOMETRY, SOURCE_LINE_EXTERNAL_ID_GEOMETRY},
            produces = TransportMapController.GEO_JSON)
    public LineFeatureResponse getLineGeometry(
            @PathVariable(required = false) UUID mapId,
            @PathVariable(required = false) String provider,
            @PathVariable(required = false) String externalId,
            @PathVariable(required = false) Long lineId,
            @PathVariable(required = false) String lineExternalId) {
        var query = new GetLineQuery(WebRefs.map(mapId, provider, externalId), WebRefs.line(lineId, lineExternalId));

        Line line = getLineUseCase.execute(query);
        if (line.getGeometry() == null) {
            throw new LineGeometryNotFoundException("line " + line.getExternalId() + " has no geometry");
        }
        return LineFeatureResponse.from(line);
    }

    @PutMapping({MAP_ID_LINE_ID_GEOMETRY, MAP_ID_LINE_EXTERNAL_ID_GEOMETRY, SOURCE_LINE_ID_GEOMETRY, SOURCE_LINE_EXTERNAL_ID_GEOMETRY})
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setLineGeometry(
            @PathVariable(required = false) UUID mapId,
            @PathVariable(required = false) String provider,
            @PathVariable(required = false) String externalId,
            @PathVariable(required = false) Long lineId,
            @PathVariable(required = false) String lineExternalId,
            @Valid @RequestBody LineGeometryRequest request) {
        updateLineUseCase.execute(request.toCommand(
                WebRefs.map(mapId, provider, externalId), WebRefs.line(lineId, lineExternalId), now()));
    }

    @DeleteMapping({MAP_ID_LINE_ID_GEOMETRY, MAP_ID_LINE_EXTERNAL_ID_GEOMETRY, SOURCE_LINE_ID_GEOMETRY, SOURCE_LINE_EXTERNAL_ID_GEOMETRY})
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void clearLineGeometry(
            @PathVariable(required = false) UUID mapId,
            @PathVariable(required = false) String provider,
            @PathVariable(required = false) String externalId,
            @PathVariable(required = false) Long lineId,
            @PathVariable(required = false) String lineExternalId) {
        clearLineGeometryUseCase.execute(new ClearLineGeometryCommand(
                WebRefs.map(mapId, provider, externalId), WebRefs.line(lineId, lineExternalId), now()));
    }

    private Instant now() {
        return Instant.now(clock);
    }
}
