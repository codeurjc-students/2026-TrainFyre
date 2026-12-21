package es.codeurjc.students.trainfyre.notifications.infrastructure.adapter.out.mail;

import es.codeurjc.students.trainfyre.notifications.application.port.out.EmailDeliveryException;
import es.codeurjc.students.trainfyre.notifications.application.port.out.EmailSenderPort;
import es.codeurjc.students.trainfyre.notifications.domain.Email;
import es.codeurjc.students.trainfyre.notifications.domain.EmailAddress;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * Sends each email as plain text through the SMTP server of {@code spring.mail.*}, from the address of
 * {@code trainfyre.mail.from}. An invalid sender stops the application at startup instead of failing on every email.
 */
@Component
@SecondaryAdapter
public class SmtpEmailSender implements EmailSenderPort {

    private final JavaMailSender mailSender;
    private final EmailAddress from;

    public SmtpEmailSender(JavaMailSender mailSender, @Value("${trainfyre.mail.from}") String from) {
        this.mailSender = mailSender;
        this.from = new EmailAddress(from);
    }

    @Override
    public void send(Email email) {
        Objects.requireNonNull(email, "email should not be null");

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from.value());
        message.setTo(email.to().value());
        message.setSubject(email.message().subject());
        message.setText(email.message().body());

        try {
            mailSender.send(message);
        } catch (MailException e) {
            throw new EmailDeliveryException("the mail service could not take the email", e);
        }
    }
}
