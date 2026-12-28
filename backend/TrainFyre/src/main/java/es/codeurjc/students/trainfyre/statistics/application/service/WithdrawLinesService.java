package es.codeurjc.students.trainfyre.statistics.application.service;

import es.codeurjc.students.trainfyre.statistics.application.port.in.WithdrawLinesUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.WithdrawLinesCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.out.LineServiceDayPort;
import es.codeurjc.students.trainfyre.statistics.domain.ConcurrentLineServiceDayUpdateException;
import es.codeurjc.students.trainfyre.statistics.domain.LineServiceDayId;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

import java.time.Instant;

/** It includes the days that the trips module does not keep, which are the ones after tomorrow. */
@Service
@AllArgsConstructor
public class WithdrawLinesService implements WithdrawLinesUseCase {

    private final LineServiceDayPort lineServiceDayPort;

    @CommandHandler
    @Override
    public Void execute(WithdrawLinesCommand command) {
        return null;
    }
}
