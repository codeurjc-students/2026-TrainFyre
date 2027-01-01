package es.codeurjc.students.trainfyre.users.application.service;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.security.domain.Role;
import es.codeurjc.students.trainfyre.users.application.port.in.command.NotifyIncidenceCommand;
import es.codeurjc.students.trainfyre.users.application.port.in.command.NotifyIncidenceCommand.IncidenceLines;
import es.codeurjc.students.trainfyre.users.application.port.out.AlertLogPort;
import es.codeurjc.students.trainfyre.users.application.port.out.AlertMailPort;
import es.codeurjc.students.trainfyre.users.application.port.out.AlertMapPort;
import es.codeurjc.students.trainfyre.users.application.port.out.UserPort;
import es.codeurjc.students.trainfyre.users.domain.AlertLine;
import es.codeurjc.students.trainfyre.users.domain.AlertMap;
import es.codeurjc.students.trainfyre.users.domain.AlertSubscription;
import es.codeurjc.students.trainfyre.users.domain.AlertedLines;
import es.codeurjc.students.trainfyre.users.domain.EmailVerification;
import es.codeurjc.students.trainfyre.users.domain.IncidenceAlert;
import es.codeurjc.students.trainfyre.users.domain.IncidenceSummary;
import es.codeurjc.students.trainfyre.users.domain.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static es.codeurjc.students.trainfyre.users.AlertSubscriptionTestBuilder.anAlertSubscription;
import static es.codeurjc.students.trainfyre.users.UserFixtures.CLOCK;
import static es.codeurjc.students.trainfyre.users.UserFixtures.CONFIRMED;
import static es.codeurjc.students.trainfyre.users.UserFixtures.NOW;
import static es.codeurjc.students.trainfyre.users.UserFixtures.passwordOf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class NotifyIncidenceServiceTest {

    private static final UUID INCIDENCE = UUID.fromString("00000000-0000-4000-8000-000000000009");
    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");
    private static final AlertMap MAP = new AlertMap(UUID.randomUUID(), new DataSource("renfe", "madrid"), "Cercanías Madrid", MADRID,
            List.of(new AlertLine(1L, "C1", "C1"), new AlertLine(2L, "C2", "Ramal")));
    private static final IncidenceSummary SUMMARY = new IncidenceSummary("Avería", "Tren averiado", "LOW", "OTHER");
    // Monday 28 December 2026, 08:30 to 09:00 in Madrid: inside the default alert window, after NOW.
    private static final Instant START = Instant.parse("2026-12-28T07:30:00Z");
    private static final Instant END = Instant.parse("2026-12-28T08:00:00Z");
    private static final NotifyIncidenceCommand COMMAND = new NotifyIncidenceCommand(INCIDENCE, 3L,
            new IncidenceLines(new DataSource("renfe", "madrid"), List.of("C2", "C1")), START, END, true, SUMMARY);
    private static final IncidenceAlert ALERT = new IncidenceAlert(INCIDENCE, 3L,
            new AlertedLines("Cercanías Madrid", MADRID, List.of("Ramal", "C1")), START, END, true, SUMMARY);

    private final AlertMapPort alertMapPort = mock(AlertMapPort.class);
    private final UserPort userPort = mock(UserPort.class);
    private final AlertLogPort alertLogPort = mock(AlertLogPort.class);
    private final AlertMailPort alertMailPort = mock(AlertMailPort.class);
    private final NotifyIncidenceService service =
            new NotifyIncidenceService(alertMapPort, userPort, alertLogPort, alertMailPort, CLOCK);

    @BeforeEach
    void setUp() {
        when(alertMapPort.findBySource(new DataSource("renfe", "madrid"))).thenReturn(Optional.of(MAP));
        when(alertLogPort.note(any(), anyLong(), anyCollection()))
                .thenAnswer(noted -> Set.copyOf(noted.<Collection<UUID>>getArgument(2)));
    }

    @Test
    void shouldEmailTheConfirmedRidersWhoseAlertsItOverlapsAndNoteThem() {
        User ana = user("ana", CONFIRMED, anAlertSubscription().withLines(1L).build());
        User luis = user("luis", CONFIRMED, anAlertSubscription().withLines(2L).build());
        when(userPort.findWithAlertsOnAnyLine(Set.of(1L, 2L))).thenReturn(List.of(ana, luis));

        assertThat(service.execute(COMMAND)).isEqualTo(2);

        InOrder order = inOrder(alertLogPort, alertMailPort);
        order.verify(alertLogPort).note(INCIDENCE, 3L, Set.of(ana.getId(), luis.getId()));
        order.verify(alertMailPort).sendIncidenceAlert(Set.of(ana.getEmail(), luis.getEmail()), ALERT);
    }

    @Test
    void shouldLeaveOutAccountsNotConfirmedAlertsThatDoNotOverlapAndRidersAlreadyTold() {
        User unconfirmed = user("nuevo", EmailVerification.forNewAccount(new EmailAddress("nuevo@trainfyre.test"),
                "token-hash", NOW), anAlertSubscription().build());
        User otherDay = user("martes", CONFIRMED, anAlertSubscription().withDays(DayOfWeek.TUESDAY).build());
        User told = user("ana", CONFIRMED, anAlertSubscription().build());
        User pending = user("luis", CONFIRMED, anAlertSubscription().build());
        when(userPort.findWithAlertsOnAnyLine(Set.of(1L, 2L))).thenReturn(List.of(unconfirmed, otherDay, told, pending));
        when(alertLogPort.note(INCIDENCE, 3L, Set.of(told.getId(), pending.getId())))
                .thenReturn(Set.of(pending.getId()));

        assertThat(service.execute(COMMAND)).isEqualTo(1);

        verify(alertMailPort).sendIncidenceAlert(Set.of(pending.getEmail()), ALERT);
    }

    @Test
    void shouldEmailNobodyWhenNoAlertIsConcerned() {
        when(userPort.findWithAlertsOnAnyLine(Set.of(1L, 2L))).thenReturn(List.of());

        assertThat(service.execute(COMMAND)).isZero();

        verifyNoInteractions(alertMailPort);
        verify(alertLogPort, never()).note(any(), anyLong(), anyCollection());
    }

    @Test
    void shouldEmailNobodyWhenTheMapOrItsLinesAreUnknown() {
        when(alertMapPort.findBySource(new DataSource("renfe", "madrid"))).thenReturn(Optional.empty());
        assertThat(service.execute(COMMAND)).isZero();

        when(alertMapPort.findBySource(new DataSource("renfe", "madrid"))).thenReturn(Optional.of(MAP));
        NotifyIncidenceCommand unknownLines = new NotifyIncidenceCommand(INCIDENCE, 3L,
                new IncidenceLines(new DataSource("renfe", "madrid"), List.of("C9")), START, END, true, SUMMARY);
        assertThat(service.execute(unknownLines)).isZero();

        verifyNoInteractions(userPort, alertMailPort);
    }

    private static User user(String name, EmailVerification verification, AlertSubscription subscription) {
        return User.reconstitute(UUID.randomUUID(), 0L, new EmailAddress(name + "@trainfyre.test"), passwordOf("password-hash"),
                Set.of(Role.USER), List.of(subscription), verification);
    }

    @Test
    void shouldTellEveryRiderAgainWhenTheIncidenceHasANewRevision() {
        User ana = user("ana", CONFIRMED, anAlertSubscription().build());
        when(userPort.findWithAlertsOnAnyLine(Set.of(1L, 2L))).thenReturn(List.of(ana));
        when(alertLogPort.note(INCIDENCE, 3L, Set.of(ana.getId()))).thenReturn(Set.of());
        NotifyIncidenceCommand nextRevision = new NotifyIncidenceCommand(INCIDENCE, 4L, COMMAND.lines(), START, END, false, SUMMARY);

        assertThat(service.execute(COMMAND)).isZero();
        assertThat(service.execute(nextRevision)).isEqualTo(1);

        verify(alertMailPort).sendIncidenceAlert(eq(Set.of(ana.getEmail())), any());
    }
}
