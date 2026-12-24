package es.codeurjc.students.trainfyre.users.infrastructure.adapter.out.mail;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.notifications.domain.NotificationRequested;
import es.codeurjc.students.trainfyre.users.domain.AlertedLines;
import es.codeurjc.students.trainfyre.users.domain.IncidenceAlert;
import es.codeurjc.students.trainfyre.users.domain.IncidenceSummary;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class NotificationAlertMailAdapterTest {

    private static final UUID ID = UUID.fromString("00000000-0000-4000-8000-000000000009");
    private static final Set<EmailAddress> TO = Set.of(new EmailAddress("ana@trainfyre.test"),
            new EmailAddress("luis@trainfyre.test"));
    private static final AlertedLines LINES = new AlertedLines("Cercanías Madrid", ZoneId.of("Europe/Madrid"),
            List.of("C1", "C2"));
    private static final Instant START = Instant.parse("2026-12-21T07:00:00Z");
    private static final Instant END = Instant.parse("2026-12-21T07:30:00Z");
    private static final IncidenceSummary SUMMARY = new IncidenceSummary("Avería en Atocha",
            "Tren averiado entre Atocha y Recoletos.", "MODERATE", "TECHNICAL_PROBLEM");

    private final ApplicationEventPublisher eventPublisher = mock(ApplicationEventPublisher.class);
    private final NotificationAlertMailAdapter adapter =
            new NotificationAlertMailAdapter(eventPublisher, "https://trainfyre.test/");

    @Test
    void shouldTellEveryRiderAboutANewIncidenceWithItsDetailsInSpanishAndTheTimesOfTheMap() {
        NotificationRequested sent = send(new IncidenceAlert(ID, 0L, LINES, START, END, false, SUMMARY));

        assertThat(sent.recipients()).isEqualTo(TO);
        assertThat(sent.message().subject()).isEqualTo("Nueva incidencia en C1, C2: Avería en Atocha");
        assertThat(sent.message().body())
                .contains("Hay una nueva incidencia en Cercanías Madrid que afecta a C1, C2 en el horario de tus alertas.")
                .contains("Avería en Atocha\nTren averiado entre Atocha y Recoletos.")
                .contains("Gravedad: Moderada")
                .contains("Causa: Problema técnico")
                .contains("Desde: 21 de diciembre de 2026, 08:00")
                .contains("Hasta: 21 de diciembre de 2026, 08:30")
                .contains("Más detalles: https://trainfyre.test/incidencias/" + ID)
                .contains("Puedes cambiarlas en https://trainfyre.test/cuenta.");
    }

    private static AlertedLines emtLines(int count) {
        return new AlertedLines("EMT Madrid", ZoneId.of("Europe/Madrid"),
                IntStream.rangeClosed(1, count).mapToObj(String::valueOf).toList());
    }

    @Test
    void shouldNameUpToFiveLines() {
        NotificationRequested sent = send(new IncidenceAlert(ID, 0L, emtLines(5), START, END, false, SUMMARY));

        assertThat(sent.message().subject()).isEqualTo("Nueva incidencia en 1, 2, 3, 4, 5: Avería en Atocha");
        assertThat(sent.message().body()).doesNotContain("Líneas:");
    }

    @Test
    void shouldCountTheLinesWhenThereAreMoreAndListThemApart() {
        NotificationRequested sent = send(new IncidenceAlert(ID, 0L, emtLines(6), START, END, false, SUMMARY));

        assertThat(sent.message().subject()).isEqualTo("Nueva incidencia en 6 líneas de EMT Madrid: Avería en Atocha");
        assertThat(sent.message().body())
                .contains("Hay una nueva incidencia en EMT Madrid que afecta a 6 líneas en el horario de tus alertas.")
                .contains("Hasta: 21 de diciembre de 2026, 08:30\nLíneas: 1, 2, 3, 4, 5, 6\n");
    }

    @Test
    void shouldSayWhenAnIncidenceIsAnUpdate() {
        NotificationRequested sent = send(new IncidenceAlert(ID, 2L, LINES, START, END, false, SUMMARY));

        assertThat(sent.message().subject()).isEqualTo("Incidencia actualizada en C1, C2: Avería en Atocha");
        assertThat(sent.message().body()).contains("Se ha actualizado una incidencia en Cercanías Madrid");
    }

    @Test
    void shouldNotGiveTheCalculatedEndOfAnIncidenceWithoutAKnownOne() {
        NotificationRequested sent = send(new IncidenceAlert(ID, 0L, LINES, START, END, true, SUMMARY));

        assertThat(sent.message().body())
                .contains("Desde: 21 de diciembre de 2026, 08:00\nHasta: sin fecha de fin prevista")
                .doesNotContain("08:30");
    }

    @Test
    void shouldGiveASingleTimeForAnInstantaneousIncidence() {
        NotificationRequested sent = send(new IncidenceAlert(ID, 0L, LINES, START, START, false,
                new IncidenceSummary("Aviso", "Cambio de andén", "INFORMATIONAL", "OTHER")));

        assertThat(sent.message().body())
                .contains("Cuándo: 21 de diciembre de 2026, 08:00")
                .contains("Gravedad: Informativa")
                .contains("Causa: Otra causa")
                .doesNotContain("Desde:");
    }

    @Test
    void shouldKeepTheSubjectOnOneLineAndUnknownConstantsAsTheyCome() {
        NotificationRequested sent = send(new IncidenceAlert(ID, 0L, LINES, START, END, false,
                new IncidenceSummary("Avería\nen Atocha", "Resumen", "EXTREME", "ALIENS")));

        assertThat(sent.message().subject()).isEqualTo("Nueva incidencia en C1, C2: Avería en Atocha");
        assertThat(sent.message().body()).contains("Gravedad: EXTREME").contains("Causa: ALIENS");
    }

    @Test
    void shouldPublishInATransactionSoTheEmailsLeaveOnceItCommits() throws NoSuchMethodException {
        var method = NotificationAlertMailAdapter.class.getMethod("sendIncidenceAlert", Set.class, IncidenceAlert.class);

        assertThat(method.isAnnotationPresent(Transactional.class)).isTrue();
    }

    private NotificationRequested send(IncidenceAlert alert) {
        adapter.sendIncidenceAlert(TO, alert);

        ArgumentCaptor<NotificationRequested> event = ArgumentCaptor.forClass(NotificationRequested.class);
        verify(eventPublisher).publishEvent(event.capture());
        return event.getValue();
    }
}
