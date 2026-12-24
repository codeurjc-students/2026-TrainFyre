package es.codeurjc.students.trainfyre.users.infrastructure.adapter.out.mail;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.notifications.domain.Message;
import es.codeurjc.students.trainfyre.notifications.domain.NotificationRequested;
import es.codeurjc.students.trainfyre.users.application.port.out.AlertMailPort;
import es.codeurjc.students.trainfyre.users.domain.IncidenceAlert;
import es.codeurjc.students.trainfyre.users.domain.IncidenceSummary;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Writes the incidence alerts in Spanish, with the times in the zone of the map, and hands them to the notifications
 * module as a {@code NotificationRequested} event. The links point at the incidence and at the account under
 * {@code trainfyre.public-url}. With more than five lines, the subject counts them and the body lists them apart. The severity and the cause use the same words as the web app.
 */
@SecondaryAdapter
@Component
public class NotificationAlertMailAdapter implements AlertMailPort {

    private static final int MAX_NAMED_LINES = 5;

    private static final DateTimeFormatter WHEN =
            DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy, HH:mm", Locale.forLanguageTag("es-ES"));

    private static final Map<String, String> SEVERITIES = Map.of(
            "CRITICAL", "Crítica",
            "HIGH", "Alta",
            "MODERATE", "Moderada",
            "LOW", "Baja",
            "INFORMATIONAL", "Informativa");

    private static final Map<String, String> CAUSES = Map.of(
            "WEATHER", "Meteorología",
            "MAINTENANCE", "Mantenimiento",
            "STRIKE", "Huelga",
            "TECHNICAL_PROBLEM", "Problema técnico",
            "MEDICAL_EMERGENCY", "Emergencia médica",
            "POLICE_ACTION", "Intervención policial",
            "HOLIDAY", "Festivo",
            "OTHER", "Otra causa");

    private static final String BODY = """
            Hola:

            %s en %s que afecta a %s en el horario de tus alertas.

            %s
            %s

            Gravedad: %s
            Causa: %s
            %s%s

            Más detalles: %s/incidencias/%s

            Recibes este correo porque tienes alertas de estas líneas en TrainFyre. Puedes cambiarlas en %s/cuenta.
            """;

    private final ApplicationEventPublisher eventPublisher;
    private final String publicUrl;

    public NotificationAlertMailAdapter(ApplicationEventPublisher eventPublisher,
                                        @Value("${trainfyre.public-url}") String publicUrl) {
        this.eventPublisher = eventPublisher;
        this.publicUrl = publicUrl.endsWith("/") ? publicUrl.substring(0, publicUrl.length() - 1) : publicUrl;
    }

    @Override
    @Transactional
    public void sendIncidenceAlert(Set<EmailAddress> to, IncidenceAlert alert) {
        eventPublisher.publishEvent(new NotificationRequested(to, new Message(subject(alert), body(alert))));
    }

    private static String subject(IncidenceAlert alert) {
        String kind = alert.isNew() ? "Nueva incidencia" : "Incidencia actualizada";
        // The subject of an email is one line: a line break there could even add mail headers.
        String name = alert.summary().name().replaceAll("\\R+", " ").strip();
        return "%s en %s: %s".formatted(kind, subjectLines(alert), name);
    }

    private String body(IncidenceAlert alert) {
        IncidenceSummary summary = alert.summary();
        String opening = alert.isNew() ? "Hay una nueva incidencia" : "Se ha actualizado una incidencia";
        return BODY.formatted(opening, alert.lines().mapName(), bodyLines(alert), summary.name(), summary.summary(),
                SEVERITIES.getOrDefault(summary.severity(), summary.severity()),
                CAUSES.getOrDefault(summary.cause(), summary.cause()),
                period(alert), lineList(alert), publicUrl, alert.incidenceId(), publicUrl);
    }

    private static boolean hasTooManyLines(IncidenceAlert alert) {
        return alert.lines().codes().size() > MAX_NAMED_LINES;
    }

    private static String subjectLines(IncidenceAlert alert) {
        return hasTooManyLines(alert) ? countedLines(alert) + " de " + alert.lines().mapName() : codes(alert);
    }

    private static String bodyLines(IncidenceAlert alert) {
        return hasTooManyLines(alert) ? countedLines(alert) : codes(alert);
    }

    private static String lineList(IncidenceAlert alert) {
        return hasTooManyLines(alert) ? "\nLíneas: " + codes(alert) : "";
    }

    private static String countedLines(IncidenceAlert alert) {
        return alert.lines().codes().size() + " líneas";
    }

    private static String codes(IncidenceAlert alert) {
        return String.join(", ", alert.lines().codes());
    }

    private static String period(IncidenceAlert alert) {
        if (alert.start().equals(alert.end())) return "Cuándo: " + when(alert, alert.start());
        String end = alert.openEnded() ? "sin fecha de fin prevista" : when(alert, alert.end());
        return "Desde: " + when(alert, alert.start()) + "\nHasta: " + end;
    }

    private static String when(IncidenceAlert alert, Instant instant) {
        return WHEN.format(instant.atZone(alert.lines().timezone()));
    }
}
