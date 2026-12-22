package es.codeurjc.students.trainfyre.notifications.infrastructure.adapter.in.event;

import es.codeurjc.students.trainfyre.notifications.application.port.in.SendNotificationUseCase;
import es.codeurjc.students.trainfyre.notifications.domain.NotificationRequested;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * Delivers every notification another module requests. It runs once the publisher's transaction has committed, in
 * another thread and transaction, so a slow or failing mail service never delays nor rolls back the publisher. The
 * event must therefore be published inside a transaction. A failure reaches the event publication registry, which
 * keeps the event as incomplete.
 */
@Component
@PrimaryAdapter
@AllArgsConstructor
public class NotificationRequestedListener {

    private final SendNotificationUseCase sendNotificationUseCase;

    @ApplicationModuleListener
    public void onNotificationRequested(NotificationRequested event) {
        Objects.requireNonNull(event, "notification request should not be null");

        sendNotificationUseCase.execute(event);
    }
}
