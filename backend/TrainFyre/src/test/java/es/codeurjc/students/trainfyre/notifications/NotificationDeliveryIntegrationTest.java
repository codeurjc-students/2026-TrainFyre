package es.codeurjc.students.trainfyre.notifications;

import com.icegreen.greenmail.junit5.GreenMailExtension;
import es.codeurjc.students.trainfyre.TestMailServer;
import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.notifications.domain.Message;
import es.codeurjc.students.trainfyre.notifications.domain.NotificationRequested;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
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
@SpringBootTest
class NotificationDeliveryIntegrationTest {

    private static final long TIMEOUT_MILLIS = Duration.ofSeconds(10).toMillis();
    private static final Message MESSAGE = new Message("Incidencia en la línea 27", "Avería en la línea 27.");

    @RegisterExtension
    static final GreenMailExtension smtp = new GreenMailExtension(TestMailServer.SMTP);

    @DynamicPropertySource
    static void useTheMailServerOfThisProcess(DynamicPropertyRegistry registry) {
        registry.add("spring.mail.port", () -> TestMailServer.PORT);
    }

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
    void shouldEmailAMessageLongerThanAShortDatabaseColumn() throws Exception {
        // The event publication registry stores the serialized event: a real email body is longer than 255 characters.
        Message longMessage = new Message("Confirma tu correo en TrainFyre", "Texto largo del correo. ".repeat(100));

        transaction.executeWithoutResult(status -> events.publishEvent(new NotificationRequested(
                Set.of(new EmailAddress("ana@example.com")), longMessage)));

        assertThat(smtp.waitForIncomingEmail(TIMEOUT_MILLIS, 1)).isTrue();
        assertThat(smtp.getReceivedMessages()[0].getSubject()).isEqualTo(longMessage.subject());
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
