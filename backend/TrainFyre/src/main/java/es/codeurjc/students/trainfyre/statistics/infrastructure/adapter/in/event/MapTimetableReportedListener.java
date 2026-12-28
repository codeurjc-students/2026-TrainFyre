package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.event;

import es.codeurjc.students.trainfyre.ingest.domain.MapTimetableReported;
import es.codeurjc.students.trainfyre.statistics.application.port.in.WithdrawLinesUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.WithdrawLinesCommand;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@PrimaryAdapter
@AllArgsConstructor
public class MapTimetableReportedListener {

    private final WithdrawLinesUseCase withdrawLinesUseCase;

    @EventListener
    public void onMapTimetableReported(MapTimetableReported event) {
        withdrawLinesUseCase.execute(new WithdrawLinesCommand(
                event.provider(), event.mapExternalId(), event.lineExternalIds(), event.importedAt(), event.serviceDates()));
    }
}
