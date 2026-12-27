package es.codeurjc.students.trainfyre.users;

import com.icegreen.greenmail.junit5.GreenMailExtension;
import es.codeurjc.students.trainfyre.PostgresTestConfiguration;
import es.codeurjc.students.trainfyre.TestMailServer;
import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.common.domain.Occurrence;
import es.codeurjc.students.trainfyre.ingest.domain.AffectedNetwork;
import es.codeurjc.students.trainfyre.ingest.domain.Cause;
import es.codeurjc.students.trainfyre.ingest.domain.Classification;
import es.codeurjc.students.trainfyre.ingest.domain.Description;
import es.codeurjc.students.trainfyre.ingest.domain.IncidenceReported;
import es.codeurjc.students.trainfyre.ingest.domain.Severity;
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
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static es.codeurjc.students.trainfyre.users.AlertSubscriptionTestBuilder.anAlertSubscription;
import static es.codeurjc.students.trainfyre.users.UserFixtures.CONFIRMED;
import static es.codeurjc.students.trainfyre.users.UserFixtures.passwordOf;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The whole path of an alert with the real application context: the network module announces a map, the statistics
 * module publishes a change of an incidence on one of its lines inside its transaction, and the rider with an alert
 * on that line receives one email through a real SMTP server held in memory by GreenMail. The database is PostgreSQL, as
 * in production, because it decides who was not told yet.
 */
@SpringBootTest(properties = {"spring.liquibase.enabled=true", "spring.jpa.hibernate.ddl-auto=validate"})
@Import(PostgresTestConfiguration.class)
class IncidenceAlertDeliveryIntegrationTest {

    private static final long TIMEOUT_MILLIS = Duration.ofSeconds(15).toMillis();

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

    @Autowired
    private UserPort userPort;

    @Test
    void shouldEmailTheRiderWithAnAlertOnTheLineOncePerRevision() throws Exception {
        String mapExternalId = "map-" + UUID.randomUUID();
        EmailAddress rider = givenARiderWithAnAlertOnTheLineOf(mapExternalId);
        IncidenceChanged change = change(mapExternalId);

        transaction.executeWithoutResult(status -> events.publishEvent(change));
        transaction.executeWithoutResult(status -> events.publishEvent(change));

        assertThat(smtp.waitForIncomingEmail(TIMEOUT_MILLIS, 1)).isTrue();
        assertThat(smtp.waitForIncomingEmail(Duration.ofSeconds(2).toMillis(), 2)).isFalse();
        MimeMessage email = smtp.getReceivedMessages()[0];
        assertThat(email.getAllRecipients()[0].toString()).isEqualTo(rider.value());
        assertThat(email.getSubject()).isEqualTo("Nueva incidencia en C1: Avería en Atocha");
    }

    @Test
    void shouldEmailTheRiderOnlyOnceWhenTheFeedRepeatsTheIncidenceWithoutChanges() {
        String mapExternalId = "map-" + UUID.randomUUID();
        givenARiderWithAnAlertOnTheLineOf(mapExternalId);
        ZonedDateTime start = ZonedDateTime.now(ZoneId.of("Europe/Madrid")).plusMinutes(10).truncatedTo(ChronoUnit.SECONDS);
        IncidenceReported report = new IncidenceReported("renfe", "alert-" + UUID.randomUUID(),
                new AffectedNetwork(mapExternalId, List.of("C1")),
                new Occurrence(start, Duration.ofMinutes(5)),
                new Description("Avería en Sol", "Tren averiado"),
                new Classification(Severity.MODERATE, Cause.TECHNICAL_PROBLEM));

        events.publishEvent(report);
        events.publishEvent(report);

        assertThat(smtp.waitForIncomingEmail(TIMEOUT_MILLIS, 1)).isTrue();
        assertThat(smtp.waitForIncomingEmail(Duration.ofSeconds(2).toMillis(), 2)).isFalse();
    }

    @Test
    void shouldEmailTheRiderOnlyOnceWhileTheEndOfANoticeWithoutDatesIsExtended() {
        String mapExternalId = "map-" + UUID.randomUUID();
        givenARiderWithAnAlertOnTheLineOf(mapExternalId);
        String externalId = "alert-" + UUID.randomUUID();
        ZonedDateTime start = ZonedDateTime.now(ZoneId.of("Europe/Madrid")).truncatedTo(ChronoUnit.SECONDS);

        for (int hours = 2; hours <= 5; hours++) {
            events.publishEvent(new IncidenceReported("renfe", externalId, new AffectedNetwork(mapExternalId, List.of("C1")),
                    new Occurrence(start, Duration.ofHours(hours), true),
                    new Description("Aseos cerrados", "Los aseos de la estación permanecerán cerrados"),
                    new Classification(Severity.INFORMATIONAL, Cause.OTHER)));
        }

        assertThat(smtp.waitForIncomingEmail(TIMEOUT_MILLIS, 1)).isTrue();
        assertThat(smtp.waitForIncomingEmail(Duration.ofSeconds(2).toMillis(), 2)).isFalse();
    }

    private EmailAddress givenARiderWithAnAlertOnTheLineOf(String mapExternalId) {
        // Another line for each test, so the riders of the others are not told.
        long lineId = ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE);
        events.publishEvent(new TransportMapSynchronized(UUID.randomUUID(), "renfe", mapExternalId, "Cercanías Madrid",
                ZoneId.of("Europe/Madrid"), List.of(new SynchronizedLine(lineId, "C1", "C1"))));
        EmailAddress rider = new EmailAddress("rider-" + UUID.randomUUID() + "@trainfyre.test");
        userPort.save(User.reconstitute(UUID.randomUUID(), null, rider, passwordOf("password-hash"), Set.of(Role.USER),
                List.of(anAlertSubscription().withLines(lineId).withWindow(LocalTime.MIN, LocalTime.of(23, 59))
                        .withDays(DayOfWeek.MONDAY, DayOfWeek.values()).withExpiration(Instant.now().plus(Duration.ofDays(30)))
                        .build()),
                CONFIRMED));
        return rider;
    }

    private static IncidenceChanged change(String mapExternalId) {
        Instant start = Instant.now().plus(Duration.ofMinutes(10));
        return new IncidenceChanged(UUID.randomUUID(), 0L,
                new IncidenceChanged.Lines("renfe", mapExternalId, List.of("C1")), start, start.plus(Duration.ofMinutes(5)), false,
                new IncidenceChanged.Details("Avería en Atocha", "Tren averiado", "MODERATE", "TECHNICAL_PROBLEM"));
    }
}
