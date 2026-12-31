package es.codeurjc.students.trainfyre.trips.application.service;

import es.codeurjc.students.trainfyre.trips.application.port.in.GetRunningTripsUseCase;
import es.codeurjc.students.trainfyre.trips.application.port.in.query.GetRunningTripsQuery;
import es.codeurjc.students.trainfyre.trips.application.port.out.TripPort;
import es.codeurjc.students.trainfyre.trips.domain.Trip;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/** Only the trips seen a short while ago are read, which are a few of the ones of the day, and each one tells whether it is running. */
@Service
@AllArgsConstructor
public class GetRunningTripsService implements GetRunningTripsUseCase {

    private final TripPort tripPort;

    @Override
    public List<Trip> execute(GetRunningTripsQuery input) {
        return tripPort.findAllSeenSince(input.provider(), input.mapExternalId(), input.lineExternalId(), Trip.liveSince(input.now())).stream()
                .filter(trip -> trip.isRunning(input.now()))
                .toList();
    }
}
