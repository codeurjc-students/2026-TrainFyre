package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.event;

import es.codeurjc.students.trainfyre.common.UpsertResult;
import es.codeurjc.students.trainfyre.ingest.domain.IncidenceReported;
import es.codeurjc.students.trainfyre.statistics.application.port.in.UpsertIncidenceUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.UpsertIncidenceCommand;
import es.codeurjc.students.trainfyre.statistics.domain.AffectedNetwork;
import es.codeurjc.students.trainfyre.statistics.domain.Cause;
import es.codeurjc.students.trainfyre.statistics.domain.Classification;
import es.codeurjc.students.trainfyre.statistics.domain.Description;
import es.codeurjc.students.trainfyre.statistics.domain.Occurrence;
import es.codeurjc.students.trainfyre.statistics.domain.Severity;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.slf4j.event.Level;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Turns every incidence reported by the ingest module into an upsert of the statistics module. It runs in the
 * thread and transaction of whoever publishes the event, so a failure of the upsert reaches the publisher.
 * Severities and causes are translated by name: both modules must keep the same constants.
 */
@Slf4j
@Component
@PrimaryAdapter
@AllArgsConstructor
public class IncidenceReportedListener {

    private final UpsertIncidenceUseCase upsertIncidenceUseCase;

    @EventListener
    public void onIncidenceReported(IncidenceReported event) {
        UpsertResult result = upsertIncidenceUseCase.execute(toCommand(event));
        // The providers repeat every incidence each minute, so the ones without changes would fill the log.
        log.atLevel(result == UpsertResult.UNCHANGED ? Level.DEBUG : Level.INFO)
                .log("Incidence {}/{} reported: {}", event.provider(), event.externalId(), result);
    }

    private static UpsertIncidenceCommand toCommand(IncidenceReported event) {
        var network = event.affectedNetwork();
        var occurrence = event.occurrence();
        var description = event.description();
        var classification = event.classification();

        return new UpsertIncidenceCommand(
                event.externalId(),
                new AffectedNetwork(event.provider(), network.mapExternalId(), network.lineExternalIds()),
                new Occurrence(occurrence.timestamp(), occurrence.duration(), occurrence.openEnded()),
                new Description(description.name(), description.summary()),
                new Classification(
                        Severity.valueOf(classification.severity().name()),
                        Cause.valueOf(classification.cause().name())));
    }

}
