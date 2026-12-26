package es.codeurjc.students.trainfyre.users.application.service;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.security.domain.AttemptLimiter;
import es.codeurjc.students.trainfyre.security.domain.ClientAddress;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * How many times the operations of the accounts that can be abused are accepted. An account is never closed for its
 * failed sign-ins alone, only for the ones of a connection: otherwise anyone could lock its owner out by failing on
 * purpose. The limits of a connection, which many people can share, are higher, and they are left out when it cannot be
 * told from others.
 *
 * <p>All the methods throw {@code TooManyAttemptsException} past the limit.
 */
@Service
@RequiredArgsConstructor
public class AccountAttemptLimits {

    private final AttemptLimiter limiter;

    void assertCanSignIn(EmailAddress account, ClientAddress client) {
        throw new UnsupportedOperationException();
    }

    void countFailedSignIn(EmailAddress account, ClientAddress client) {
        throw new UnsupportedOperationException();
    }

    void assertCanCheckPassword(UUID account) {
        throw new UnsupportedOperationException();
    }

    void countWrongPassword(UUID account) {
        throw new UnsupportedOperationException();
    }

    /** Counts what may end up sending an email, even if in the end it does not: asking also tells which addresses have an account. */
    void countEmailRequest(ClientAddress client) {
        throw new UnsupportedOperationException();
    }

    void countConfirmationTo(EmailAddress address) {
        throw new UnsupportedOperationException();
    }

    /** It has to be counted whether or not the address has an account, because the limit must not tell it. */
    void countRecoveryOf(EmailAddress address) {
        throw new UnsupportedOperationException();
    }
}
