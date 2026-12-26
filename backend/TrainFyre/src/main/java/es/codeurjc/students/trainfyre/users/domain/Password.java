package es.codeurjc.students.trainfyre.users.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

/**
 * The password of an account, of which only the {@code hash} is known, chosen at {@code changedAt}.
 *
 * @throws NullPointerException if any value is {@code null}
 */
@ValueObject
public record Password(String hash, Instant changedAt) {

    public Password {
        Objects.requireNonNull(hash, "hash should not be null");
        Objects.requireNonNull(changedAt, "changedAt should not be null");
    }

    /** Whether it changed after {@code signedInAt}, which is only known to the second. */
    public boolean isChangedAfter(Instant signedInAt) {
        return changedAt.truncatedTo(ChronoUnit.SECONDS).isAfter(signedInAt);
    }

    @Override
    public String toString() {
        return "Password[hash=****, changedAt=" + changedAt + "]";
    }
}
