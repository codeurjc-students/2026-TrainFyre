package es.codeurjc.students.trainfyre.users;

import com.icegreen.greenmail.junit5.GreenMailExtension;
import com.icegreen.greenmail.util.ServerSetupTest;
import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.network.domain.event.SynchronizedLine;
import es.codeurjc.students.trainfyre.network.domain.event.TransportMapSynchronized;
import es.codeurjc.students.trainfyre.security.domain.Role;
import es.codeurjc.students.trainfyre.statistics.domain.event.IncidenceChanged;
import es.codeurjc.students.trainfyre.users.application.port.out.UserPort;
import es.codeurjc.students.trainfyre.users.domain.User;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static es.codeurjc.students.trainfyre.users.AlertSubscriptionTestBuilder.anAlertSubscription;
import static es.codeurjc.students.trainfyre.users.UserFixtures.CONFIRMED;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The whole path of an alert with the real application context: the network module announces a map, the statistics
 * module publishes a change of an incidence on one of its lines inside its transaction, and the rider with an alert
 * on that line receives one email through a real SMTP server held in memory by GreenMail.
 */
@SpringBootTest(properties = "spring.mail.port=3025")
class IncidenceAlertDeliveryIntegrationTest {

    private static final long TIMEOUT_MILLIS = Duration.ofSeconds(15).toMillis();
    private static final long LINE_ID = 424_242L;

    @RegisterExtension
    static final GreenMailExtension smtp = new GreenMailExtension(ServerSetupTest.SMTP);

    @Autowired
    private ApplicationEventPublisher events;

    @Autowired
    private TransactionTemplate transaction;

    @Autowired
    private UserPort userPort;

    @Test
    void shouldEmailTheRiderWithAnAlertOnTheLineOncePerVersion() throws Exception {
        String mapExternalId = "map-" + UUID.randomUUID();
        events.publishEvent(new TransportMapSynchronized(UUID.randomUUID(), "renfe", mapExternalId, "Cercanías Madrid",
                ZoneId.of("Europe/Madrid"), List.of(new SynchronizedLine(LINE_ID, "C1", "C1"))));
        EmailAddress rider = new EmailAddress("rider-" + UUID.randomUUID() + "@trainfyre.test");
        userPort.save(User.reconstitute(UUID.randomUUID(), null, rider, "password-hash", Set.of(Role.USER),
                List.of(anAlertSubscription().withLines(LINE_ID).withWindow(LocalTime.MIN, LocalTime.of(23, 59))
                        .withDays(DayOfWeek.MONDAY, DayOfWeek.values()).withExpiration(Instant.now().plus(Duration.ofDays(30)))
                        .build()),
                CONFIRMED));
        IncidenceChanged change = change(mapExternalId);

        transaction.executeWithoutResult(status -> events.publishEvent(change));
        transaction.executeWithoutResult(status -> events.publishEvent(change));

        assertThat(smtp.waitForIncomingEmail(TIMEOUT_MILLIS, 1)).isTrue();
        assertThat(smtp.waitForIncomingEmail(Duration.ofSeconds(2).toMillis(), 2)).isFalse();
        MimeMessage email = smtp.getReceivedMessages()[0];
        assertThat(email.getAllRecipients()[0].toString()).isEqualTo(rider.value());
        assertThat(email.getSubject()).isEqualTo("Nueva incidencia en C1: Avería en Atocha");
    }

    private static IncidenceChanged change(String mapExternalId) {
        Instant start = Instant.now().plus(Duration.ofMinutes(10));
        return new IncidenceChanged(UUID.randomUUID(), 0L,
                new IncidenceChanged.Lines("renfe", mapExternalId, List.of("C1")), start, start.plus(Duration.ofMinutes(5)), false,
                new IncidenceChanged.Details("Avería en Atocha", "Tren averiado", "MODERATE", "TECHNICAL_PROBLEM"));
    }
}
