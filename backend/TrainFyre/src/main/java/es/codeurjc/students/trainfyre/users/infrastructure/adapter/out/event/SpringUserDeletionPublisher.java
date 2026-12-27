package es.codeurjc.students.trainfyre.users.infrastructure.adapter.out.event;

import es.codeurjc.students.trainfyre.users.application.port.out.UserDeletionPublisherPort;
import es.codeurjc.students.trainfyre.users.domain.event.UserDeleted;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * Publishes the deletions as Spring application events, in a transaction, so the modules that listen after the commit
 * receive them.
 */
@Component
@SecondaryAdapter
@AllArgsConstructor
public class SpringUserDeletionPublisher implements UserDeletionPublisherPort {

    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional
    public void publish(UserDeleted event) {
        Objects.requireNonNull(event, "event should not be null");
        eventPublisher.publishEvent(event);
    }
}
