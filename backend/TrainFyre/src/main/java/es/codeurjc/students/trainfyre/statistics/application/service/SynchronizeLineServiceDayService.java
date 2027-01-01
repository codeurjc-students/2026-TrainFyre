package es.codeurjc.students.trainfyre.statistics.application.service;

import es.codeurjc.students.trainfyre.common.RetryOnce;
import es.codeurjc.students.trainfyre.statistics.application.port.in.SynchronizeLineServiceDayUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.SynchronizeLineServiceDayCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.out.LineServiceDayPort;
import es.codeurjc.students.trainfyre.statistics.domain.ConcurrentLineServiceDayUpdateException;
import es.codeurjc.students.trainfyre.statistics.domain.LineServiceDay;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class SynchronizeLineServiceDayService implements SynchronizeLineServiceDayUseCase {

    private final LineServiceDayPort lineServiceDayPort;

    @CommandHandler
    @Override
    public Void execute(SynchronizeLineServiceDayCommand input) {
        // The day can be assessed at the same time.
        RetryOnce.on(() -> synchronize(input), ConcurrentLineServiceDayUpdateException.class);
        return null;
    }

    private void synchronize(SynchronizeLineServiceDayCommand command) {
        LineServiceDay day = lineServiceDayPort.findById(command.id()).orElseGet(() -> LineServiceDay.of(command.id()));
        boolean isNew = day.getVersion() == null;

        if (day.synchronizeWith(command.trips()) || isNew) lineServiceDayPort.save(day);
    }
}
