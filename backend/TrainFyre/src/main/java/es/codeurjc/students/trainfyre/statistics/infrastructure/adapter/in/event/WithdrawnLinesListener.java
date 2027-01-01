package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.event;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.ingest.domain.MapTimetableReported;
import es.codeurjc.students.trainfyre.statistics.application.port.in.WithdrawServiceDaysUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.WithdrawServiceDaysCommand;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@PrimaryAdapter
@AllArgsConstructor
public class WithdrawnLinesListener {

    private final WithdrawServiceDaysUseCase withdrawServiceDaysUseCase;

    @EventListener
    public void onMapTimetableReported(MapTimetableReported event) {
        withdrawServiceDaysUseCase.execute(new WithdrawServiceDaysCommand(
                new DataSource(event.provider(), event.mapExternalId()), event.lineExternalIds(), event.importedAt(), event.serviceDates()));
    }
}
