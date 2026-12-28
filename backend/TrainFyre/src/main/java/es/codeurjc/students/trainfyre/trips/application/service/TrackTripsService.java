package es.codeurjc.students.trainfyre.trips.application.service;

import es.codeurjc.students.trainfyre.trips.application.port.in.TrackTripsCommand;
import es.codeurjc.students.trainfyre.trips.application.port.in.TrackTripsUseCase;
import es.codeurjc.students.trainfyre.trips.application.port.out.TripPort;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class TrackTripsService implements TrackTripsUseCase {

    private final TripPort tripPort;

    @CommandHandler
    @Override
    public Void execute(TrackTripsCommand command) {
        return null;
    }
}
