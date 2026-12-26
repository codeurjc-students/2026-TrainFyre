package es.codeurjc.students.trainfyre.users.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

/**
 * The password of an account, of which only the {@code hash} is known, chosen at {@code changedAt}. Whoever forgets it
 * can ask for a link that lets them choose another; {@code recovery} is the token of the last one asked for, or
 * {@code null}.
 *
 * @throws NullPointerException if {@code hash} or {@code changedAt} are {@code null}
 */
@ValueObject
public record Password(String hash, Instant changedAt, LinkToken recovery) {

    public static final Duration RECOVERY_PERIOD = Duration.ofMinutes(30);

    public Password {
        Objects.requireNonNull(hash, "hash should not be null");
        Objects.requireNonNull(changedAt, "changedAt should not be null");
    }

    /** A password that has just been chosen, with nothing to recover. */
    public static Password chosenAt(Instant now, String hash) {
        return new Password(hash, now, null);
    }

    /** Whether it changed after {@code signedInAt}, which is only known to the second. */
    public boolean isChangedAfter(Instant signedInAt) {
        return changedAt.truncatedTo(ChronoUnit.SECONDS).isAfter(signedInAt);
    }

    @Override
    public String toString() {
        return "Password[hash=****, changedAt=" + changedAt + ", recovery=" + recovery + "]";
    }
}
