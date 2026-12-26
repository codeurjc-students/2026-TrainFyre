package es.codeurjc.students.trainfyre.users.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Objects;

/**
 * The secret token of a link sent by email. Only its SHA-256 {@code hash} is kept, so a leaked database does not open
 * any link. It can be used until {@code expiresAt}, excluded.
 *
 * @throws NullPointerException if any value is {@code null}
 * @throws IllegalArgumentException if {@code hash} is blank
 */
@ValueObject
public record LinkToken(String hash, Instant expiresAt) {

    public LinkToken {
        Objects.requireNonNull(hash, "hash should not be null");
        Objects.requireNonNull(expiresAt, "expiresAt should not be null");
        if (hash.isBlank()) throw new IllegalArgumentException("hash should not be blank");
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

    /** Whether {@code hash} is the one of this token and it has not expired at {@code now}. */
    public boolean isOpenedBy(String hash, Instant now) {
        // Compared in constant time, so the time taken does not tell how much of a guess was right.
        return hash != null
                && MessageDigest.isEqual(this.hash.getBytes(StandardCharsets.UTF_8), hash.getBytes(StandardCharsets.UTF_8))
                && !isExpiredAt(now);
    }
}
