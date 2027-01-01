package es.codeurjc.students.trainfyre.trips.infrastructure.adapter.in.web;

import es.codeurjc.students.trainfyre.common.domain.LineSource;
import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.trips.application.port.in.GetDeparturesUseCase;
import es.codeurjc.students.trainfyre.trips.application.port.in.query.GetDeparturesQuery;
import es.codeurjc.students.trainfyre.trips.infrastructure.adapter.in.web.response.DepartureResponse;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.util.List;

/** Tells anyone what leaves a stop of a line next. The line and the stop are addressed by their source, as in the running trips. */
@AllArgsConstructor
@PrimaryAdapter
@RestController
@RequestMapping("/api/v2/trips")
public class DepartureController {

    private final GetDeparturesUseCase getDeparturesUseCase;
    private final Clock clock;

    @GetMapping("/departures")
    public List<DepartureResponse> getDepartures(
            @RequestParam @NotBlank String provider, @RequestParam @NotBlank String mapExternalId, @RequestParam @NotBlank String lineExternalId,
            @RequestParam String stopExternalId) {
        var query = new GetDeparturesQuery(new LineSource(new DataSource(provider, mapExternalId), lineExternalId), stopExternalId, clock.instant());

        return getDeparturesUseCase.execute(query).stream().map(DepartureResponse::from).toList();
    }
}
