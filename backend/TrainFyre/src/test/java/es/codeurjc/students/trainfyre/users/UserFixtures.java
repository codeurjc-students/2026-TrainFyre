package es.codeurjc.students.trainfyre.users;

import es.codeurjc.students.trainfyre.users.domain.EmailVerification;

import java.time.Instant;

/**
 * Shared values for tests of the users module.
 */
public final class UserFixtures {

    /** An account registered on 1 January 2026 whose address is confirmed, with nothing waiting. */
    public static final EmailVerification CONFIRMED =
            EmailVerification.confirmedSince(Instant.parse("2026-01-01T00:00:00Z"));

    private UserFixtures() {
    }
}
