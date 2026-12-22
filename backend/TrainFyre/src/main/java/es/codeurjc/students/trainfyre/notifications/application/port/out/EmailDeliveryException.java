package es.codeurjc.students.trainfyre.notifications.application.port.out;

/**
 * The mail service could not take an email, for instance because it is unreachable or rejects the recipient.
 */
public class EmailDeliveryException extends RuntimeException {

    public EmailDeliveryException(String message, Throwable cause) {
        super(message, cause);
    }
}
