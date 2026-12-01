package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web;

import es.codeurjc.students.trainfyre.network.application.port.in.CreateLineUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.DeleteLineUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.GetAllLinesUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.GetLineUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.UpdateLineUseCase;
import es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.request.LineRequest;
import es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.request.UpdateLineRequest;
import es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.response.LineResponse;
import lombok.RequiredArgsConstructor;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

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

    private final CreateLineUseCase createLineUseCase;
    private final GetAllLinesUseCase getAllLinesUseCase;
    private final GetLineUseCase getLineUseCase;
    private final UpdateLineUseCase updateLineUseCase;
    private final DeleteLineUseCase deleteLineUseCase;
    private final Clock clock;

    @PostMapping({MAP_BY_ID_LINES, MAP_BY_SOURCE_LINES})
    public ResponseEntity<Void> createLine(
            @PathVariable(required = false) UUID mapId,
            @PathVariable(required = false) String provider,
            @PathVariable(required = false) String externalId,
            @RequestBody LineRequest request) {
        throw new UnsupportedOperationException();
    }

    @GetMapping({MAP_BY_ID_LINES, MAP_BY_SOURCE_LINES})
    public List<LineResponse> getLines(
            @PathVariable(required = false) UUID mapId,
            @PathVariable(required = false) String provider,
            @PathVariable(required = false) String externalId) {
        throw new UnsupportedOperationException();
    }

    @GetMapping({MAP_ID_LINE_ID, MAP_ID_LINE_EXTERNAL_ID, SOURCE_LINE_ID, SOURCE_LINE_EXTERNAL_ID})
    public LineResponse getLine(
            @PathVariable(required = false) UUID mapId,
            @PathVariable(required = false) String provider,
            @PathVariable(required = false) String externalId,
            @PathVariable(required = false) Long lineId,
            @PathVariable(required = false) String lineExternalId) {
        throw new UnsupportedOperationException();
    }

    @PatchMapping({MAP_ID_LINE_ID, MAP_ID_LINE_EXTERNAL_ID, SOURCE_LINE_ID, SOURCE_LINE_EXTERNAL_ID})
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateLine(
            @PathVariable(required = false) UUID mapId,
            @PathVariable(required = false) String provider,
            @PathVariable(required = false) String externalId,
            @PathVariable(required = false) Long lineId,
            @PathVariable(required = false) String lineExternalId,
            @RequestBody UpdateLineRequest request) {
        throw new UnsupportedOperationException();
    }

    @DeleteMapping({MAP_ID_LINE_ID, MAP_ID_LINE_EXTERNAL_ID, SOURCE_LINE_ID, SOURCE_LINE_EXTERNAL_ID})
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteLine(
            @PathVariable(required = false) UUID mapId,
            @PathVariable(required = false) String provider,
            @PathVariable(required = false) String externalId,
            @PathVariable(required = false) Long lineId,
            @PathVariable(required = false) String lineExternalId) {
        throw new UnsupportedOperationException();
    }
}
