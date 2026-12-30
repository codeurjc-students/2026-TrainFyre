package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.web;

import es.codeurjc.students.trainfyre.ingest.application.port.in.GetSourceStatusesUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.query.GetSourceStatusesQuery;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.web.response.SourceStatusResponse;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Tells the administrators whether the sources of the providers are up to date.
 */
@AllArgsConstructor
@PrimaryAdapter
@RestController
@RequestMapping("/api/v2/sources")
public class SourceStatusController {

    private final GetSourceStatusesUseCase getSourceStatusesUseCase;

    @GetMapping
    public List<SourceStatusResponse> getSources() {
        return getSourceStatusesUseCase.execute(new GetSourceStatusesQuery()).stream().map(SourceStatusResponse::from).toList();
    }
}
