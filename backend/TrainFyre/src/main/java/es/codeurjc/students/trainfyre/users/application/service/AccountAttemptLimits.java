package es.codeurjc.students.trainfyre.users.application.service;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.security.domain.AttemptLimit;
import es.codeurjc.students.trainfyre.security.domain.AttemptLimiter;
import es.codeurjc.students.trainfyre.security.domain.ClientAddress;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.UUID;

/**
 * How many times the operations of the accounts that can be abused are accepted. An account is never closed for its
 * failed sign-ins alone, only for the ones of a connection: otherwise anyone could lock its owner out by failing on
 * purpose. The limits of a connection, which a whole university or company can share, are much higher, and they are left
 * out when it cannot be told from others.
 *
 * <p>All the methods throw {@code TooManyAttemptsException} past the limit.
 */
@Service
public class AccountAttemptLimits {

    private static final Duration PASSWORD_PERIOD = Duration.ofMinutes(15);
    private static final Duration EMAIL_PERIOD = Duration.ofHours(1);
    private static final Duration DAY = Duration.ofDays(1);
    private static final String ALL_ACCOUNTS = "all";

    private static final AttemptLimit SIGN_IN = new AttemptLimit("sign-ins of an account", 30, PASSWORD_PERIOD);
    private static final AttemptLimit SIGN_IN_TO_ACCOUNT = new AttemptLimit("failed sign-ins of an account", 10, PASSWORD_PERIOD);
    private static final AttemptLimit SIGN_IN_FROM_CONNECTION = new AttemptLimit("failed sign-ins of a connection", 100, PASSWORD_PERIOD);
    private static final AttemptLimit CURRENT_PASSWORD = new AttemptLimit("wrong current passwords", 10, PASSWORD_PERIOD);
    private static final AttemptLimit EMAILS_OF_CONNECTION = new AttemptLimit("emails of a connection", 50, EMAIL_PERIOD);
    private static final AttemptLimit CONFIRMATIONS = new AttemptLimit("confirmation emails", 3, EMAIL_PERIOD);
    private static final AttemptLimit RECOVERIES = new AttemptLimit("recovery emails", 3, EMAIL_PERIOD);

    private final AttemptLimiter limiter;
    private final AttemptLimit accountEmails;

    /**
     * @param accountEmailsPerDay how many emails of the daily quota of the mail provider the accounts can use: the rest
     *         are for the notices of the incidences
     */
    public AccountAttemptLimits(AttemptLimiter limiter, @Value("${trainfyre.mail.account-emails-per-day}") int accountEmailsPerDay) {
        this.limiter = limiter;
        this.accountEmails = new AttemptLimit("emails of the accounts", accountEmailsPerDay, DAY);
    }

    void assertCanSignIn(EmailAddress account, ClientAddress client) {
        limiter.assertAllowed(SIGN_IN_TO_ACCOUNT, from(client, account));
        if (client.identifiable()) limiter.assertAllowed(SIGN_IN_FROM_CONNECTION, client.network());
    }

    void countFailedSignIn(EmailAddress account, ClientAddress client) {
        if (client.identifiable()) limiter.count(SIGN_IN_FROM_CONNECTION, client.network());
        limiter.count(SIGN_IN_TO_ACCOUNT, from(client, account));
    }

    /** Counts also the correct ones: checking a password is expensive on purpose, so repeating it would busy the server. */
    void countSignIn(EmailAddress account, ClientAddress client) {
        if (client.identifiable()) limiter.count(SIGN_IN, from(client, account));
    }

    void assertCanCheckPassword(UUID account) {
        limiter.assertAllowed(CURRENT_PASSWORD, account.toString());
    }

    void countWrongPassword(UUID account) {
        limiter.count(CURRENT_PASSWORD, account.toString());
    }

    /**
     * Counts what may end up sending an email, even if in the end it does not: asking also tells which addresses have an
     * account. For the same reason, it is here where everybody is told that there are no emails left for today.
     */
    void countEmailRequest(ClientAddress client) {
        limiter.assertAllowed(accountEmails, ALL_ACCOUNTS);
        if (client.identifiable()) limiter.count(EMAILS_OF_CONNECTION, client.network());
    }

    void countConfirmationTo(EmailAddress address) {
        limiter.count(CONFIRMATIONS, address.value());
        countAccountEmail();
    }

    /** Counts an email that is going to be sent to an account, whoever it is for. */
    void countAccountEmail() {
        limiter.count(accountEmails, ALL_ACCOUNTS);
    }

    /** It has to be counted whether or not the address has an account, because the limit must not tell it. */
    void countRecoveryOf(EmailAddress address) {
        limiter.count(RECOVERIES, address.value());
    }

    private static String from(ClientAddress client, EmailAddress account) {
        return client.network() + " " + account.value();
    }
}
