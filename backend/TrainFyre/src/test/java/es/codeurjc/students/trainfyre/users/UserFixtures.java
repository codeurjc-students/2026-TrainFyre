package es.codeurjc.students.trainfyre.users;

import es.codeurjc.students.trainfyre.security.domain.ClientAddress;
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

    /** When the accounts of the tests were registered, with the password they have. */
    public static final Instant REGISTERED_AT = Instant.parse("2026-01-01T00:00:00Z");

    /** An account registered at {@link #REGISTERED_AT} whose address is confirmed, with nothing waiting. */
    public static final EmailVerification CONFIRMED =
            EmailVerification.confirmedSince(REGISTERED_AT);

    /** The instant of {@link #CLOCK}. */
    public static final Instant NOW = Instant.parse("2026-12-21T10:00:00Z");

    /** A clock stopped at {@link #NOW}. */
    public static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    /** A confirmation token as the links carry it, and the hash kept of it. */
    public static final String TOKEN = "confirmation-token";
    public static final String TOKEN_HASH = LinkToken.hashOf(TOKEN);

    /** The password that whoever changes an account writes to prove that it is theirs. */
    public static final String CURRENT_PASSWORD = "current-password";

    /** The connection that the requests of the tests come from. */
    public static final ClientAddress CLIENT = ClientAddress.of("203.0.113.7");

    /** The password of an account with {@code hash}, the one it has had since it was registered. */
    public static Password passwordOf(String hash) {
        return Password.chosenAt(REGISTERED_AT, hash);
    }

    private UserFixtures() {
    }
}
