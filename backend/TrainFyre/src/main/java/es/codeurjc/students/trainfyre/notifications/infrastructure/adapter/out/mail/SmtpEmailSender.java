package es.codeurjc.students.trainfyre.notifications.infrastructure.adapter.out.mail;

import es.codeurjc.students.trainfyre.notifications.application.port.out.EmailSenderPort;
import es.codeurjc.students.trainfyre.notifications.domain.Email;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
@SecondaryAdapter
public class SmtpEmailSender implements EmailSenderPort {

    private final JavaMailSender mailSender;

    public SmtpEmailSender(JavaMailSender mailSender, @Value("${trainfyre.mail.from}") String from) {
        this.mailSender = mailSender;
    }

    @Override
    public void send(Email email) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
