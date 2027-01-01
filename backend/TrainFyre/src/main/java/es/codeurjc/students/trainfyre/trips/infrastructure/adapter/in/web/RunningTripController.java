package es.codeurjc.students.trainfyre.trips.infrastructure.adapter.in.web;

import es.codeurjc.students.trainfyre.common.domain.LineSource;
import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.trips.application.port.in.GetRunningTripsUseCase;
import es.codeurjc.students.trainfyre.trips.application.port.in.query.GetRunningTripsQuery;
import es.codeurjc.students.trainfyre.trips.infrastructure.adapter.in.web.response.RunningTripResponse;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

/**
 * Tells anyone where the vehicles of a line are now. A line is addressed by its source, because its trips do not know the ids of
 * the network.
 */
@AllArgsConstructor
@PrimaryAdapter
@RestController
@RequestMapping("/api/v2/trips")
public class RunningTripController {

    private final GetRunningTripsUseCase getRunningTripsUseCase;
    private final Clock clock;

    @GetMapping("/running")
    public List<RunningTripResponse> getRunningTrips(
            @RequestParam @NotBlank String provider, @RequestParam @NotBlank String mapExternalId, @RequestParam @NotBlank String lineExternalId) {
        Instant now = clock.instant();
        var query = new GetRunningTripsQuery(new LineSource(new DataSource(provider, mapExternalId), lineExternalId), now);

        return getRunningTripsUseCase.execute(query).stream().map(trip -> RunningTripResponse.from(trip, now)).toList();
    }
}
