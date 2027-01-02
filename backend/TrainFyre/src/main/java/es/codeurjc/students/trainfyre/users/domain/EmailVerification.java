package es.codeurjc.students.trainfyre.users.domain;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import org.jmolecules.ddd.annotation.ValueObject;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Whether the address of an account has been confirmed, and the address waiting for confirmation, if any. A new
 * account is not confirmed and waits for its own address; it has {@link #CONFIRMATION_PERIOD} from
 * {@code registeredAt} to confirm it, and resending the link or changing the address does not extend that deadline.
 * A confirmed account keeps its address while a change waits, and each change gets its own period. Only confirmed
 * accounts receive alerts.
 *
 * @throws NullPointerException if {@code registeredAt} is {@code null}
 * @throws IllegalArgumentException if an account that is not confirmed has nothing waiting for confirmation
 */
@ValueObject
public record EmailVerification(Instant registeredAt, boolean confirmed, EmailConfirmation pending) {

    public static final Duration CONFIRMATION_PERIOD = Duration.ofHours(24);

    private static final String NOW_REQUIRED = "now should not be null";

    public EmailVerification {
        Objects.requireNonNull(registeredAt, "registeredAt should not be null");
        if (!confirmed && pending == null) {
            throw new IllegalArgumentException("an account that is not confirmed should wait for its address");
        }
    }

    /** A new account, registered at {@code now}, waiting for {@code email} to be confirmed with {@code tokenHash}. */
    public static EmailVerification forNewAccount(EmailAddress email, String tokenHash, Instant now) {
        return new EmailVerification(now, false, new EmailConfirmation(email, new LinkToken(tokenHash, now.plus(CONFIRMATION_PERIOD))));
    }

    /** An account whose address was confirmed, with nothing waiting. */
    public static EmailVerification confirmedSince(Instant registeredAt) {
        return new EmailVerification(registeredAt, true, null);
    }

    /**
     * The verification once the address waiting has been confirmed with the token of {@code tokenHash}.
     *
     * @throws InvalidEmailConfirmationException if nothing waits, the token is another or it has expired
     */
    public EmailVerification confirm(String tokenHash, Instant now) {
        Objects.requireNonNull(now, NOW_REQUIRED);
        if (pending == null || !pending.token().isOpenedBy(tokenHash, now)) throw new InvalidEmailConfirmationException();
        return confirmedSince(registeredAt);
    }

    /** The verification waiting for {@code email} to be confirmed with {@code tokenHash}, replacing what waited. */
    public EmailVerification requestChange(EmailAddress email, String tokenHash, Instant now) {
        Objects.requireNonNull(now, NOW_REQUIRED);
        Instant expiresAt = confirmed ? now.plus(CONFIRMATION_PERIOD) : pending.token().expiresAt();
        return new EmailVerification(registeredAt, confirmed, new EmailConfirmation(email, new LinkToken(tokenHash, expiresAt)));
    }

    /**
     * The verification waiting for the same address with a new token, without extending its deadline.
     *
     * @throws InvalidEmailConfirmationException if nothing waits or it has expired
     */
    public EmailVerification renew(String tokenHash, Instant now) {
        Objects.requireNonNull(now, NOW_REQUIRED);
        if (pending == null || pending.token().isExpiredAt(now)) throw new InvalidEmailConfirmationException();
        LinkToken token = new LinkToken(tokenHash, pending.token().expiresAt());
        return new EmailVerification(registeredAt, confirmed, new EmailConfirmation(pending.email(), token));
    }

    /** The verification without the new address that waited, if any. A new account goes on waiting for its own. */
    public EmailVerification withoutChange() {
        return confirmed ? confirmedSince(registeredAt) : this;
    }

    /** The new address a confirmed account is waiting to confirm at {@code now}, if any. */
    public Optional<EmailAddress> pendingChange(Instant now) {
        return confirmed && pending != null && !pending.token().isExpiredAt(now)
                ? Optional.of(pending.email())
                : Optional.empty();
    }
}
