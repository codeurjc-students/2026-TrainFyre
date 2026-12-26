package es.codeurjc.students.trainfyre.users.application.port.out;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

/**
 * Emails about the account itself, as opposed to alerts.
 */
@SecondaryPort
public interface AccountMailPort {

    /** Why an address is asked to be confirmed, which changes what the email says. */
    enum ConfirmationPurpose {
        /** A new account, deleted if it is not confirmed in time. */
        NEW_ACCOUNT,
        /** A confirmed account moving to another address, which keeps the old one until then. */
        EMAIL_CHANGE;

        /** A confirmed account confirms a change; one that is not confirmed is still a new account. */
        public static ConfirmationPurpose forAccount(boolean confirmed) {
            return confirmed ? EMAIL_CHANGE : NEW_ACCOUNT;
        }
    }

    /** Sends {@code to} the link that confirms it with {@code token}. */
    void sendEmailConfirmation(EmailAddress to, String token, ConfirmationPurpose purpose);

    /** Sends {@code to} the link that lets it choose another password with {@code token}. */
    void sendPasswordRecovery(EmailAddress to, String token);
}
