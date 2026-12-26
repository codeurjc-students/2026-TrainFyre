package es.codeurjc.students.trainfyre.users;

import es.codeurjc.students.trainfyre.users.domain.LinkToken;
import es.codeurjc.students.trainfyre.users.domain.Password;
import es.codeurjc.students.trainfyre.users.domain.EmailVerification;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

/**
 * Shared values for tests of the users module.
 */
public final class UserFixtures {

    /** An account registered on 1 January 2026 whose address is confirmed, with nothing waiting. */
    public static final EmailVerification CONFIRMED =
            EmailVerification.confirmedSince(Instant.parse("2026-01-01T00:00:00Z"));

    /** The instant of {@link #CLOCK}. */
    public static final Instant NOW = Instant.parse("2026-12-21T10:00:00Z");

    /** A clock stopped at {@link #NOW}. */
    public static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    /** A confirmation token as the links carry it, and the hash kept of it. */
    public static final String TOKEN = "confirmation-token";
    public static final String TOKEN_HASH = LinkToken.hashOf(TOKEN);

    /** The password of an account that keeps {@code hash}. */
    public static Password passwordOf(String hash) {
        return new Password(hash);
    }

    private UserFixtures() {
    }
}
