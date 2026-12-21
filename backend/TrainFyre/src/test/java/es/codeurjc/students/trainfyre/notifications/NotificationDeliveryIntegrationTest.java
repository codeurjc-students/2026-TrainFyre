package es.codeurjc.students.trainfyre.notifications;

import com.icegreen.greenmail.junit5.GreenMailExtension;
import com.icegreen.greenmail.util.ServerSetupTest;
import es.codeurjc.students.trainfyre.notifications.domain.EmailAddress;
import es.codeurjc.students.trainfyre.notifications.domain.Message;
import es.codeurjc.students.trainfyre.notifications.domain.NotificationRequested;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.util.Arrays;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Another module publishes a {@link NotificationRequested} inside its transaction, with the real application context,
 * the real event publication registry and a real SMTP server held in memory by GreenMail. Only the port of the SMTP
 * server comes from the test; the rest is the default configuration of the application.
 */
@SpringBootTest(properties = "spring.mail.port=3025")
class NotificationDeliveryIntegrationTest {

    private static final long TIMEOUT_MILLIS = Duration.ofSeconds(10).toMillis();
    private static final Message MESSAGE = new Message("Incidencia en la línea 27", "Avería en la línea 27.");

    @RegisterExtension
    static final GreenMailExtension smtp = new GreenMailExtension(ServerSetupTest.SMTP);

    @Autowired
    private ApplicationEventPublisher events;
    @Autowired
    private TransactionTemplate transaction;

    @Test
    void shouldEmailEveryRecipientOnceThePublisherCommits() throws Exception {
        transaction.executeWithoutResult(status -> events.publishEvent(new NotificationRequested(
                Set.of(new EmailAddress("ana@example.com"), new EmailAddress("luis@example.com")), MESSAGE)));

        assertThat(smtp.waitForIncomingEmail(TIMEOUT_MILLIS, 2)).isTrue();
        MimeMessage[] received = smtp.getReceivedMessages();
        assertThat(Arrays.stream(received).map(NotificationDeliveryIntegrationTest::recipient))
                .containsExactlyInAnyOrder("ana@example.com", "luis@example.com");
        assertThat(received).allSatisfy(email -> assertThat(email.getSubject()).isEqualTo(MESSAGE.subject()));
    }

    @Test
    void shouldNotEmailAnybodyWhenThePublisherRollsBack() {
        transaction.executeWithoutResult(status -> {
            events.publishEvent(new NotificationRequested(Set.of(new EmailAddress("ana@example.com")), MESSAGE));
            status.setRollbackOnly();
        });

        assertThat(smtp.waitForIncomingEmail(Duration.ofSeconds(2).toMillis(), 1)).isFalse();
    }

    private static String recipient(MimeMessage email) {
        try {
            return email.getAllRecipients()[0].toString();
        } catch (jakarta.mail.MessagingException e) {
            throw new IllegalStateException(e);
        }
    }
}
