package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.event;

import es.codeurjc.students.trainfyre.statistics.application.port.out.IncidenceChangePublisherPort;
import es.codeurjc.students.trainfyre.statistics.domain.event.IncidenceChanged;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * Publishes the changes as Spring application events, in a transaction, so the modules that listen after the
 * commit receive them.
 */
@Component
@SecondaryAdapter
@AllArgsConstructor
public class SpringIncidenceChangePublisher implements IncidenceChangePublisherPort {

    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional
    public void publish(IncidenceChanged event) {
        Objects.requireNonNull(event, "event should not be null");
        eventPublisher.publishEvent(event);
    }
}
