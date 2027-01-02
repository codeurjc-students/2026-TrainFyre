package es.codeurjc.students.trainfyre.trips.application.service;

import es.codeurjc.students.trainfyre.common.SharedAnswers;
import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.common.domain.LineSource;
import es.codeurjc.students.trainfyre.trips.application.port.in.GetDeparturesUseCase;
import es.codeurjc.students.trainfyre.trips.application.port.in.query.GetDeparturesQuery;
import es.codeurjc.students.trainfyre.trips.application.port.out.TripPort;
import es.codeurjc.students.trainfyre.trips.domain.Departure;
import es.codeurjc.students.trainfyre.trips.domain.Departures;
import es.codeurjc.students.trainfyre.trips.domain.Trip;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The trips that departed up to a day ago are read too, because they may still be on their way to the stop. They are
 * remembered for each line and not for each stop, so the riders of all its stops share them.
 */
@Service
@RequiredArgsConstructor
public class GetDeparturesService implements GetDeparturesUseCase {

    private static final Duration LONGEST_TRIP = Duration.ofDays(1);

    private static final Duration MAX_AGE = Duration.ofSeconds(10);
    /** A line has about 1 MB of trips. */
    private static final int MAX_LINES = 30;
    private static final int MAX_DAYS = 100;

    private final TripPort tripPort;
    private final SharedAnswers<LineSource, List<Trip>> tripsOfLines = new SharedAnswers<>(MAX_AGE, MAX_LINES);
    private final SharedAnswers<MapDay, Boolean> begunDays = new SharedAnswers<>(MAX_AGE, MAX_DAYS);

    @Override
    public List<Departure> execute(GetDeparturesQuery input) {
        List<Trip> trips = tripsOfLines.get(input.line(), input.now(),
                () -> tripPort.findAllDepartingSince(input.line(), input.now().minus(LONGEST_TRIP)));
        List<Departure> departures = Departures.next(trips, input.stopExternalId(), input.now());
        Set<LocalDate> knownDays = departures.stream()
                .map(departure -> departure.trip().serviceDate())
                .distinct()
                .filter(day -> begunDays.get(new MapDay(input.line().map(), day), input.now(),
                        () -> tripPort.hasServiceBegun(input.line().map(), day, input.now())))
                .collect(Collectors.toSet());

        return departures.stream().filter(departure -> knownDays.contains(departure.trip().serviceDate())).toList();
    }

    private record MapDay(DataSource map, LocalDate day) {
    }
}
