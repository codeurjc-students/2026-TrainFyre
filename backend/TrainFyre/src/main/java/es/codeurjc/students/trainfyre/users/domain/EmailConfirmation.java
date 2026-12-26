package es.codeurjc.students.trainfyre.users.domain;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import org.jmolecules.ddd.annotation.ValueObject;

import java.util.Objects;

/**
 * An address waiting to be confirmed with the {@code token} of the link sent to {@code email}.
 *
 * @throws NullPointerException if any value is {@code null}
 */
@ValueObject
public record EmailConfirmation(EmailAddress email, LinkToken token) {

    public EmailConfirmation {
        Objects.requireNonNull(email, "email should not be null");
        Objects.requireNonNull(token, "token should not be null");
    }
}
