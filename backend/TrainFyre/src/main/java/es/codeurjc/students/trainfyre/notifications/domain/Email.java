package es.codeurjc.students.trainfyre.notifications.domain;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import org.jmolecules.ddd.annotation.ValueObject;

import java.util.Objects;

/**
 * One email ready to be delivered to a single recipient. The sender is not part of it: the application sets it from
 * its configuration.
 *
 * @throws NullPointerException if {@code to} or {@code message} is {@code null}
 */
@ValueObject
public record Email(EmailAddress to, Message message) {

    public Email {
        Objects.requireNonNull(to, "recipient should not be null");
        Objects.requireNonNull(message, "message should not be null");
    }
}
