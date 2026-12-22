package es.codeurjc.students.trainfyre.users.domain;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import org.jmolecules.ddd.annotation.ValueObject;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Objects;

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

    public EmailConfirmation {
        Objects.requireNonNull(email, "email should not be null");
        Objects.requireNonNull(tokenHash, "tokenHash should not be null");
        Objects.requireNonNull(expiresAt, "expiresAt should not be null");
        if (tokenHash.isBlank()) throw new IllegalArgumentException("tokenHash should not be blank");
    }

    /**
     * The hash kept for a token sent by email: SHA-256 in lower-case hexadecimal.
     *
     * @throws NullPointerException if {@code token} is {@code null}
     * @throws IllegalArgumentException if {@code token} is blank
     */
    public static String hashOf(String token) {
        Objects.requireNonNull(token, "token should not be null");
        if (token.isBlank()) throw new IllegalArgumentException("token should not be blank");
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("every Java platform must support SHA-256", exception);
        }
    }

    public boolean isExpiredAt(Instant now) {
        return !now.isBefore(expiresAt);
    }

    /** Whether {@code tokenHash} is the one of this confirmation and it has not expired at {@code now}. */
    public boolean isConfirmedBy(String tokenHash, Instant now) {
        // Compared in constant time, so the time taken does not tell how much of a guess was right.
        return tokenHash != null
                && MessageDigest.isEqual(this.tokenHash.getBytes(StandardCharsets.UTF_8),
                        tokenHash.getBytes(StandardCharsets.UTF_8))
                && !isExpiredAt(now);
    }

    /** The same confirmation with the hash of a new token: same address and same deadline. */
    public EmailConfirmation withTokenHash(String tokenHash) {
        return new EmailConfirmation(email, tokenHash, expiresAt);
    }
}
