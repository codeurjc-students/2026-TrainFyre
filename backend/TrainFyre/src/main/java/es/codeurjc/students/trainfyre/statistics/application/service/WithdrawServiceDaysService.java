package es.codeurjc.students.trainfyre.statistics.application.service;

import es.codeurjc.students.trainfyre.common.RetryOnce;
import es.codeurjc.students.trainfyre.statistics.application.port.in.WithdrawServiceDaysUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.WithdrawServiceDaysCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.out.LineServiceDayPort;
import es.codeurjc.students.trainfyre.statistics.domain.ConcurrentLineServiceDayUpdateException;
import es.codeurjc.students.trainfyre.statistics.domain.LineServiceDayId;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

import java.time.Instant;

/** It includes the days that the trips module does not keep, which are the ones after tomorrow. */
@Slf4j
@Service
@AllArgsConstructor
public class WithdrawServiceDaysService implements WithdrawServiceDaysUseCase {

    private final LineServiceDayPort lineServiceDayPort;

    @CommandHandler
    @Override
    public Void execute(WithdrawServiceDaysCommand command) {
        lineServiceDayPort.findAllOpenIds().stream()
                .filter(id -> isWithdrawn(id, command))
                .forEach(id -> withdrawOrLog(id, command.importedAt()));
        return null;
    }

    private static boolean isWithdrawn(LineServiceDayId id, WithdrawServiceDaysCommand command) {
        return id.provider().equals(command.provider())
                && id.mapExternalId().equals(command.mapExternalId())
                && command.serviceDates().contains(id.serviceDate())
                && !command.lineExternalIds().contains(id.lineExternalId());
    }

    private void withdrawOrLog(LineServiceDayId id, Instant withdrawnAt) {
        try {
            // The day can be changed at the same time.
            RetryOnce.on(() -> withdraw(id, withdrawnAt), ConcurrentLineServiceDayUpdateException.class);
        } catch (RuntimeException failure) {
            log.error("The withdrawn line {}/{}/{} could not lose its trips on {}",
                    id.provider(), id.mapExternalId(), id.lineExternalId(), id.serviceDate(), failure);
        }
    }


    private void withdraw(LineServiceDayId id, Instant withdrawnAt) {
        lineServiceDayPort.findById(id)
                .filter(day -> day.withdraw(withdrawnAt))
                .ifPresent(lineServiceDayPort::save);
    }
}
