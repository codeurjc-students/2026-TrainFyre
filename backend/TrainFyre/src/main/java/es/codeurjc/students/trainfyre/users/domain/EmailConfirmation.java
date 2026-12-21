package es.codeurjc.students.trainfyre.users.domain;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import org.jmolecules.ddd.annotation.ValueObject;

import java.time.Instant;

/**
 * An address waiting to be confirmed: the link sent to {@code email} carries a secret token, and only its SHA-256
 * {@code tokenHash} is kept, so a leaked database does not confirm anything. It can be used until {@code expiresAt},
 * excluded.
 *
 * @throws NullPointerException if any value is {@code null}
 * @throws IllegalArgumentException if {@code tokenHash} is blank
 */
@ValueObject
public record EmailConfirmation(EmailAddress email, String tokenHash, Instant expiresAt) {

    /**
     * The hash kept for a token sent by email: SHA-256 in lower-case hexadecimal.
     *
     * @throws NullPointerException if {@code token} is {@code null}
     * @throws IllegalArgumentException if {@code token} is blank
     */
    public static String hashOf(String token) {
        throw new UnsupportedOperationException("not implemented yet");
    }

    public boolean isExpiredAt(Instant now) {
        throw new UnsupportedOperationException("not implemented yet");
    }

    /** Whether {@code tokenHash} is the one of this confirmation and it has not expired at {@code now}. */
    public boolean isConfirmedBy(String tokenHash, Instant now) {
        throw new UnsupportedOperationException("not implemented yet");
    }

    /** The same confirmation with the hash of a new token: same address and same deadline. */
    public EmailConfirmation withTokenHash(String tokenHash) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
