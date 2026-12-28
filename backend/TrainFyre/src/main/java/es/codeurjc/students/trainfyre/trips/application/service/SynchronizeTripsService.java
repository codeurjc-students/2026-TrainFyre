package es.codeurjc.students.trainfyre.trips.application.service;

import es.codeurjc.students.trainfyre.trips.application.port.in.SynchronizeTripsCommand;
import es.codeurjc.students.trainfyre.trips.application.port.in.SynchronizeTripsUseCase;
import es.codeurjc.students.trainfyre.trips.application.port.out.LineServiceDayPublisherPort;
import es.codeurjc.students.trainfyre.trips.application.port.out.TripPort;
import es.codeurjc.students.trainfyre.trips.domain.ConcurrentTripUpdateException;
import es.codeurjc.students.trainfyre.trips.domain.LineDay;
import es.codeurjc.students.trainfyre.trips.domain.TimetableChanges;
import es.codeurjc.students.trainfyre.trips.domain.Trip;
import es.codeurjc.students.trainfyre.trips.domain.TripId;
import es.codeurjc.students.trainfyre.trips.domain.event.LineServiceDaySynchronized;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/**
 * Only the trips of today and tomorrow are kept with all their stops, because they are the ones that can be seen moving. The
 * later days are published as the timetable says. It has no transaction of its own: the trips are already saved when the day is
 * published, so a failure of a listener does not undo them, and the next timetable publishes the day again. A trip that is stored
 * in another line stays there until that line deletes it.
 */
@Service
@AllArgsConstructor
public class SynchronizeTripsService implements SynchronizeTripsUseCase {

    private final TripPort tripPort;
    private final LineServiceDayPublisherPort publisher;

    @CommandHandler
    @Override
    public Void execute(SynchronizeTripsCommand command) {
        LocalDate tomorrow = LocalDate.ofInstant(command.importedAt(), command.timezone()).plusDays(1);
        boolean kept = !command.lineDay().serviceDate().isAfter(tomorrow);

        publisher.publish(summaryOf(command.lineDay(), kept ? synchronizeWithRetry(command) : command.trips()));
        return null;
    }

    private List<Trip> synchronizeWithRetry(SynchronizeTripsCommand command) {
        try {
            return synchronize(command);
        } catch (ConcurrentTripUpdateException conflict) {
            // A reading of the trains changed the trips at the same time: read them again, once.
            return synchronize(command);
        }
    }

    private List<Trip> synchronize(SynchronizeTripsCommand command) {
        Set<TripId> inOtherLines = tripPort.findIdsInOtherLines(command.lineDay(), command.trips().stream().map(Trip::getId).toList());
        List<Trip> planned = command.trips().stream().filter(trip -> !inOtherLines.contains(trip.getId())).toList();

        TimetableChanges changes = TimetableChanges.between(tripPort.findAllOf(command.lineDay()), planned, command.importedAt());
        if (!changes.isEmpty()) tripPort.apply(changes);

        return changes.trips();
    }

    private static LineServiceDaySynchronized summaryOf(LineDay lineDay, List<Trip> trips) {
        return new LineServiceDaySynchronized(
                lineDay.provider(), lineDay.mapExternalId(), lineDay.lineExternalId(), lineDay.serviceDate(),
                trips.stream().map(Trip::summary).toList());
    }
}
