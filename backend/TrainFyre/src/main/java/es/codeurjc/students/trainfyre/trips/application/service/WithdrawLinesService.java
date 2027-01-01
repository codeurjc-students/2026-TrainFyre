package es.codeurjc.students.trainfyre.trips.application.service;

import es.codeurjc.students.trainfyre.trips.application.port.in.SynchronizeTripsCommand;
import es.codeurjc.students.trainfyre.trips.application.port.in.SynchronizeTripsUseCase;
import es.codeurjc.students.trainfyre.trips.application.port.in.WithdrawLinesCommand;
import es.codeurjc.students.trainfyre.trips.application.port.in.WithdrawLinesUseCase;
import es.codeurjc.students.trainfyre.trips.application.port.out.TripPort;
import es.codeurjc.students.trainfyre.trips.domain.LineDay;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * For a line that is not in the timetable any more, its days are like the ones of a timetable without trips: the ones that have
 * not left are deleted and the others stay.
 */
@Slf4j
@Service
@AllArgsConstructor
public class WithdrawLinesService implements WithdrawLinesUseCase {

    private final TripPort tripPort;
    private final SynchronizeTripsUseCase synchronizeTripsUseCase;

    @CommandHandler
    @Override
    public Void execute(WithdrawLinesCommand command) {
        tripPort.findLineDays().stream()
                .filter(lineDay -> isWithdrawn(lineDay, command))
                .forEach(lineDay -> withdraw(lineDay, command));
        return null;
    }

    private static boolean isWithdrawn(LineDay lineDay, WithdrawLinesCommand command) {
        return lineDay.line().map().equals(command.map())
                && command.serviceDates().contains(lineDay.serviceDate())
                && !command.lineExternalIds().contains(lineDay.line().externalId());
    }

    private void withdraw(LineDay lineDay, WithdrawLinesCommand command) {
        try {
            synchronizeTripsUseCase.execute(new SynchronizeTripsCommand(lineDay, command.timezone(), command.importedAt(), List.of()));
        } catch (RuntimeException failure) {
            log.error("The withdrawn line {} could not lose its trips on {}", lineDay.line(), lineDay.serviceDate(), failure);
        }
    }
}
