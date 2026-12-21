package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.event;

import es.codeurjc.students.trainfyre.statistics.application.port.out.IncidenceChangePublisherPort;
import es.codeurjc.students.trainfyre.statistics.domain.event.IncidenceChanged;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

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
    public void publish(IncidenceChanged event) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
