package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.event;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.statistics.domain.event.IncidenceChanged;
import es.codeurjc.students.trainfyre.users.application.port.in.NotifyIncidenceUseCase;
import es.codeurjc.students.trainfyre.users.application.port.in.command.NotifyIncidenceCommand;
import es.codeurjc.students.trainfyre.users.application.port.in.command.NotifyIncidenceCommand.IncidenceLines;
import es.codeurjc.students.trainfyre.users.domain.IncidenceSummary;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/**
 * Tells the riders concerned about each incidence created or changed in the statistics module. It runs after that
 * module commits, in a transaction of its own, so the alert log and the emails succeed or fail together.
 */
@Component
@PrimaryAdapter
@AllArgsConstructor
public class IncidenceChangedListener {

    private final NotifyIncidenceUseCase notifyIncidenceUseCase;

    @ApplicationModuleListener
    public void onIncidenceChanged(IncidenceChanged event) {
        IncidenceChanged.Lines lines = event.lines();
        IncidenceChanged.Details details = event.details();
        notifyIncidenceUseCase.execute(new NotifyIncidenceCommand(event.incidenceId(), event.revision(),
                new IncidenceLines(new DataSource(lines.provider(), lines.mapExternalId()), lines.lineExternalIds()),
                event.start(), event.end(), event.openEnded(),
                new IncidenceSummary(details.name(), details.summary(), details.severity(), details.cause())));
    }
}
