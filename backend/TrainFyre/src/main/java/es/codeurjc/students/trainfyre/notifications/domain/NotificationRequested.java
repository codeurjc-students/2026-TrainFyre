package es.codeurjc.students.trainfyre.notifications.domain;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import org.jmolecules.event.annotation.DomainEvent;

import java.util.Objects;
import java.util.Set;

/**
 * Another module asks for a message to be delivered to some recipients. Whoever publishes it decides who must be
 * told and what to say; the notifications module only delivers it, one email per recipient, so nobody sees the
 * addresses of the others. The recipients are kept as an immutable copy.
 *
 * @throws NullPointerException if {@code recipients}, any of them, or {@code message} is {@code null}
 * @throws IllegalArgumentException if there are no recipients
 */
@DomainEvent
public record NotificationRequested(Set<EmailAddress> recipients, Message message) {

    public NotificationRequested {
        Objects.requireNonNull(recipients, "recipients should not be null");
        recipients = Set.copyOf(recipients);
        if (recipients.isEmpty()) throw new IllegalArgumentException("there should be at least one recipient");
        Objects.requireNonNull(message, "message should not be null");
    }
}
