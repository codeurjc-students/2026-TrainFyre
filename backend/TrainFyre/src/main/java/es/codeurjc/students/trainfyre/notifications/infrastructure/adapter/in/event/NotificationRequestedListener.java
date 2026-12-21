package es.codeurjc.students.trainfyre.notifications.infrastructure.adapter.in.event;

import es.codeurjc.students.trainfyre.notifications.application.port.in.SendNotificationUseCase;
import es.codeurjc.students.trainfyre.notifications.domain.NotificationRequested;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.stereotype.Component;

@Component
@PrimaryAdapter
@AllArgsConstructor
public class NotificationRequestedListener {

    private final SendNotificationUseCase sendNotificationUseCase;

    public void onNotificationRequested(NotificationRequested event) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
