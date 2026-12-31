package es.codeurjc.students.trainfyre.trips.application.service;

import es.codeurjc.students.trainfyre.trips.application.port.in.GetDeparturesUseCase;
import es.codeurjc.students.trainfyre.trips.application.port.in.query.GetDeparturesQuery;
import es.codeurjc.students.trainfyre.trips.application.port.out.TripPort;
import es.codeurjc.students.trainfyre.trips.domain.Departure;
import es.codeurjc.students.trainfyre.trips.domain.Departures;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** The trips that departed up to a day ago are read too, because they may still be on their way to the stop. */
@Service
@AllArgsConstructor
public class GetDeparturesService implements GetDeparturesUseCase {

    private static final Duration LONGEST_TRIP = Duration.ofDays(1);

    private final TripPort tripPort;

    @Override
    public List<Departure> execute(GetDeparturesQuery input) {
        List<Departure> departures = Departures.next(tripPort.findAllDepartingSince(
                input.provider(), input.mapExternalId(), input.lineExternalId(), input.now().minus(LONGEST_TRIP)), input.stopExternalId(), input.now());
        Set<LocalDate> knownDays = departures.stream()
                .map(departure -> departure.trip().serviceDate())
                .distinct()
                .filter(day -> tripPort.hasServiceBegun(input.provider(), input.mapExternalId(), day, input.now()))
                .collect(Collectors.toSet());

        return departures.stream().filter(departure -> knownDays.contains(departure.trip().serviceDate())).toList();
    }
}
