package es.codeurjc.students.trainfyre.statistics.application.service;

import es.codeurjc.students.trainfyre.common.UpsertResult;
import es.codeurjc.students.trainfyre.statistics.application.port.in.UpsertIncidenceUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.UpsertIncidenceCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.out.IncidenceChangePublisherPort;
import es.codeurjc.students.trainfyre.statistics.application.port.out.IncidencePort;
import es.codeurjc.students.trainfyre.statistics.domain.ConcurrentIncidenceUpdateException;
import es.codeurjc.students.trainfyre.statistics.domain.Incidence;
import es.codeurjc.students.trainfyre.statistics.domain.event.IncidenceChanged;
import es.codeurjc.students.trainfyre.statistics.domain.IncidenceAlreadyExistsException;
import es.codeurjc.students.trainfyre.statistics.domain.IncidenceDetails;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;

@Service
@AllArgsConstructor
public class UpsertIncidenceService implements UpsertIncidenceUseCase {

    private static final String NOTICE_SUFFIX = "/notice";

    private final IncidencePort incidencePort;
    private final IncidenceChangePublisherPort changePublisher;
    private final Clock clock;

    @CommandHandler
    @Override
    public UpsertResult execute(UpsertIncidenceCommand input) {
        try {
            return upsert(input);
        } catch (IncidenceAlreadyExistsException | ConcurrentIncidenceUpdateException conflict) {
            // Another report wrote the same incidence at the same time: read it again and apply this one on top, once.
            return upsert(input);
        }
    }

    private UpsertResult upsert(UpsertIncidenceCommand command) {
        return incidencePort.findByExternalId(command.affectedNetwork().provider(), command.externalId())
                .map(stored -> update(stored, command))
                .orElseGet(() -> create(command));
    }

    private UpsertResult create(UpsertIncidenceCommand command) {
        saveAndPublish(Incidence.createIncidence(
                command.externalId(), command.affectedNetwork(), command.occurrence(), command.description(), command.classification()));

        return UpsertResult.CREATED;
    }

    private UpsertResult update(Incidence stored, UpsertIncidenceCommand command) {
        IncidenceDetails reported = new IncidenceDetails(
                command.affectedNetwork(), command.occurrence(), command.description(), command.classification(), command.externalId());

        if (stored.isDismissed() || stored.getIncidenceDetails().equals(reported)) {
            incidencePort.noteReported(stored.getId(), clock.instant());
            return UpsertResult.UNCHANGED;
        }

        if (stored.hasDisturbedTheServiceBefore(clock.instant()) && !reported.disturbsTheService()) return endAndUpsertNotice(stored, command);

        stored.changeDetails(command.affectedNetwork(), command.occurrence(), command.description(), command.classification());
        saveAndPublish(stored);

        return UpsertResult.UPDATED;
    }

    /**
     * Its provider says that it is solved: it ends, but it keeps what it did to the service, and what the provider says now is
     * another incidence.
     */
    private UpsertResult endAndUpsertNotice(Incidence stored, UpsertIncidenceCommand command) {
        Instant now = clock.instant();
        if (stored.endAt(now)) saveAndPublish(stored);
        else incidencePort.noteReported(stored.getId(), now);

        return upsert(command.withExternalId(command.externalId() + NOTICE_SUFFIX));
    }

    private void saveAndPublish(Incidence incidence) {
        incidencePort.save(incidence);
        changePublisher.publish(IncidenceChanged.of(incidence));
        incidencePort.noteReported(incidence.getId(), clock.instant());
    }
}
