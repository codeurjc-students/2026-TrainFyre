package es.codeurjc.students.trainfyre.trips.infrastructure.adapter.in.event;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.ingest.domain.MapTimetableReported;
import es.codeurjc.students.trainfyre.trips.application.port.in.WithdrawLinesUseCase;
import es.codeurjc.students.trainfyre.trips.application.port.in.WithdrawLinesCommand;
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
                new DataSource(event.provider(), event.mapExternalId()), event.lineExternalIds(), event.timezone(), event.importedAt(), event.serviceDates()));
    }
}
