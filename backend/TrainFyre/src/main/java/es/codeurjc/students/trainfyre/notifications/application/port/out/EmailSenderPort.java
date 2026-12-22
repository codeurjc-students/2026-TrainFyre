package es.codeurjc.students.trainfyre.notifications.application.port.out;

import es.codeurjc.students.trainfyre.notifications.domain.Email;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

/**
 * Hands an email to a mail service, which sets the sender.
 */
@SecondaryPort
public interface EmailSenderPort {

    /**
     * @throws NullPointerException if {@code email} is {@code null}
     * @throws EmailDeliveryException if the mail service cannot take the email
     */
    void send(Email email);
}
