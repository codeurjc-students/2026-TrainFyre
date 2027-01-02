package es.codeurjc.students.trainfyre.trips.application.service;

import es.codeurjc.students.trainfyre.common.SharedAnswers;
import es.codeurjc.students.trainfyre.common.domain.LineSource;
import es.codeurjc.students.trainfyre.trips.application.port.in.GetRunningTripsUseCase;
import es.codeurjc.students.trainfyre.trips.application.port.in.query.GetRunningTripsQuery;
import es.codeurjc.students.trainfyre.trips.application.port.out.TripPort;
import es.codeurjc.students.trainfyre.trips.domain.Trip;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;

/**
 * Only the trips seen a short while ago are read, which are a few of the ones of the day. The riders of a line share them for
 * some seconds, and each one tells whether it is running at the moment of each question.
 */
@Service
@RequiredArgsConstructor
public class GetRunningTripsService implements GetRunningTripsUseCase {

    private static final Duration MAX_AGE = Duration.ofSeconds(10);
    private static final int MAX_LINES = 200;

    private final TripPort tripPort;
    private final SharedAnswers<LineSource, List<Trip>> tripsOfLines = new SharedAnswers<>(MAX_AGE, MAX_LINES);

    @Override
    public List<Trip> execute(GetRunningTripsQuery input) {
        return tripsOfLines.get(input.line(), input.now(), () -> tripPort.findAllSeenSince(input.line(), Trip.liveSince(input.now()))).stream()
                .filter(trip -> trip.isRunning(input.now()))
                .toList();
    }
}
