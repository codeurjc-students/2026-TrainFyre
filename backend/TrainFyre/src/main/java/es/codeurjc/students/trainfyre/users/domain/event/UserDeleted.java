package es.codeurjc.students.trainfyre.users.domain.event;

import org.jmolecules.event.annotation.DomainEvent;

import java.util.Objects;
import java.util.UUID;

/**
 * An account no longer exists, so whoever keeps something of its owner has to delete it.
 *
 * @throws NullPointerException if the user id is {@code null}
 */
@DomainEvent
public record UserDeleted(UUID userId) {

    public UserDeleted {
        Objects.requireNonNull(userId, "user id should not be null");
    }
}
