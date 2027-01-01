package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.common.Pageable;
import es.codeurjc.students.trainfyre.common.PagedResponse;
import es.codeurjc.students.trainfyre.statistics.application.port.in.CreateIncidenceUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.DeleteIncidenceUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.GetAllIncidencesPaginatedUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.GetIncidenceByIdUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.UpdateIncidenceUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.DeleteIncidenceCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetAllIncidencesPaginatedQuery;
import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetIncidenceByIdQuery;
import es.codeurjc.students.trainfyre.statistics.domain.IncidenceFilter;
import es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.request.CreateIncidenceRequest;
import es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.request.UpdateIncidenceRequest;
import es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.response.IncidenceCreatedResponse;
import es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.response.IncidenceResponse;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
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
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.time.Clock;
import java.util.UUID;

@AllArgsConstructor
@PrimaryAdapter
@RestController
@RequestMapping("/api/v2/incidences")
public class IncidenceController {

    private final CreateIncidenceUseCase createIncidenceUseCase;
    private final GetAllIncidencesPaginatedUseCase getAllIncidencesPaginatedUseCase;
    private final GetIncidenceByIdUseCase getIncidenceByIdUseCase;
    private final UpdateIncidenceUseCase updateIncidenceUseCase;
    private final DeleteIncidenceUseCase deleteIncidenceUseCase;
    private final Clock clock;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<IncidenceCreatedResponse> createIncidence(@Valid @RequestBody CreateIncidenceRequest request) {
        UUID id = createIncidenceUseCase.execute(request.toCommand());

        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri().path("/{id}").build(id);
        return ResponseEntity.created(location).body(new IncidenceCreatedResponse(id));
    }

    /** The incidences of a map, the ones that are current now, or both; without parameters, every one. */
    @GetMapping
    public PagedResponse<IncidenceResponse> getAllIncidencesPaginated(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "" + GetAllIncidencesPaginatedQuery.MAX_SIZE) int size,
            @RequestParam(required = false) String provider,
            @RequestParam(required = false) String mapExternalId,
            @RequestParam(defaultValue = "false") boolean current
    ) {
        IncidenceFilter filter = new IncidenceFilter(mapOf(provider, mapExternalId), current ? clock.instant() : null);
        GetAllIncidencesPaginatedQuery query = new GetAllIncidencesPaginatedQuery(new Pageable(page, size), filter);
        return IncidenceResponse.fromPage(getAllIncidencesPaginatedUseCase.execute(query));
    }

    /** Two providers can use the same external id, so a map is only known by both. */
    private static DataSource mapOf(String provider, String externalId) {
        if (provider == null && externalId == null) return null;
        if (provider == null || externalId == null || provider.isBlank() || externalId.isBlank()) {
            throw new IllegalArgumentException("provider and map external id should be given together and not be blank");
        }
        return new DataSource(provider, externalId);
    }

    @GetMapping("/{id}")
    public IncidenceResponse getIncidenceById(@PathVariable("id") UUID id) {
        return IncidenceResponse.from(id, getIncidenceByIdUseCase.execute(new GetIncidenceByIdQuery(id)));
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Void updateIncidence(@PathVariable("id") UUID id, @Valid @RequestBody UpdateIncidenceRequest request) {
        return updateIncidenceUseCase.execute(request.toCommand(id));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Void deleteIncidence(@PathVariable("id") UUID id) {
        return deleteIncidenceUseCase.execute(new DeleteIncidenceCommand(id));
    }
}
