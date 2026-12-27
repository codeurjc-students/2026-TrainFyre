package es.codeurjc.students.trainfyre.trips.application.service;

import es.codeurjc.students.trainfyre.trips.application.port.in.DeleteOldTripsUseCase;
import es.codeurjc.students.trainfyre.trips.application.port.out.TripPort;
import es.codeurjc.students.trainfyre.trips.domain.TripRetention;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
@AllArgsConstructor
public class DeleteOldTripsService implements DeleteOldTripsUseCase {

    private final TripPort tripPort;
    private final TripRetention retention;

    @CommandHandler
    @Override
    public Integer execute(Instant now) {
        return tripPort.deleteBefore(retention.firstDayKept(now));
    }
}
