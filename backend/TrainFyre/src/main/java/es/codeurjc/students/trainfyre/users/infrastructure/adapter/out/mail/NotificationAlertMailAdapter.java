package es.codeurjc.students.trainfyre.users.infrastructure.adapter.out.mail;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.users.application.port.out.AlertMailPort;
import es.codeurjc.students.trainfyre.users.domain.IncidenceAlert;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Writes the incidence alerts in Spanish, with the times in the zone of the map, and hands them to the notifications
 * module as a {@code NotificationRequested} event. The links point at the incidence and at the account under
 * {@code trainfyre.public-url}.
 */
@SecondaryAdapter
@Component
public class NotificationAlertMailAdapter implements AlertMailPort {

    private final ApplicationEventPublisher eventPublisher;
    private final String publicUrl;

    public NotificationAlertMailAdapter(ApplicationEventPublisher eventPublisher,
                                        @Value("${trainfyre.public-url}") String publicUrl) {
        this.eventPublisher = eventPublisher;
        this.publicUrl = publicUrl.endsWith("/") ? publicUrl.substring(0, publicUrl.length() - 1) : publicUrl;
    }

    @Override
    public void sendIncidenceAlert(Set<EmailAddress> to, IncidenceAlert alert) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
