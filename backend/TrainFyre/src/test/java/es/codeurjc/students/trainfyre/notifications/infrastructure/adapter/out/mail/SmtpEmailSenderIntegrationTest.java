package es.codeurjc.students.trainfyre.notifications.infrastructure.adapter.out.mail;

import com.icegreen.greenmail.junit5.GreenMailExtension;
import com.icegreen.greenmail.util.ServerSetupTest;
import es.codeurjc.students.trainfyre.notifications.application.port.out.EmailDeliveryException;
import es.codeurjc.students.trainfyre.notifications.domain.Email;
import es.codeurjc.students.trainfyre.notifications.domain.EmailAddress;
import es.codeurjc.students.trainfyre.notifications.domain.Message;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Sends through a real SMTP server held in memory by GreenMail, with the mail settings Spring Boot uses by default
 * (UTF-8), and checks what reaches the recipient's inbox.
 */
class SmtpEmailSenderIntegrationTest {

    private static final String FROM = "alertas@trainfyre.example";
    private static final String SUBJECT = "Incidencia en la línea 27";
    private static final String BODY = "Avería en la línea 27.\r\nRetraso estimado: 20 minutos.";

    @RegisterExtension
    static final GreenMailExtension smtp = new GreenMailExtension(ServerSetupTest.SMTP);

    private static JavaMailSenderImpl mailSenderOn(int port) {
        JavaMailSenderImpl mailSender = new JavaMailSenderImpl();
        mailSender.setHost("localhost");
        mailSender.setPort(port);
        mailSender.setDefaultEncoding(StandardCharsets.UTF_8.name());
        return mailSender;
    }

    @Test
    void shouldDeliverToTheInboxOfTheRecipientFromTheConfiguredSenderKeepingAccentsAndLineBreaks() throws Exception {
        SmtpEmailSender sender = new SmtpEmailSender(mailSenderOn(smtp.getSmtp().getPort()), FROM);

        sender.send(new Email(new EmailAddress("ana@example.com"), new Message(SUBJECT, BODY)));

        MimeMessage[] received = smtp.getReceivedMessages();
        assertThat(received).hasSize(1);
        assertThat(received[0].getAllRecipients()).extracting(Object::toString).containsExactly("ana@example.com");
        assertThat(received[0].getFrom()).extracting(Object::toString).containsExactly(FROM);
        assertThat(received[0].getSubject()).isEqualTo(SUBJECT);
        assertThat(received[0].getContent()).asString().isEqualTo(BODY);
    }

    @Test
    void shouldReportAsUndeliverableWhenTheMailServiceCannotBeReached() {
        int closedPort = smtp.getSmtp().getPort() + 1;
        SmtpEmailSender sender = new SmtpEmailSender(mailSenderOn(closedPort), FROM);
        Email email = new Email(new EmailAddress("ana@example.com"), new Message(SUBJECT, BODY));

        assertThatThrownBy(() -> sender.send(email)).isInstanceOf(EmailDeliveryException.class);
    }
}
