package es.codeurjc.students.trainfyre.notifications.application.service;

import es.codeurjc.students.trainfyre.notifications.application.port.in.SendNotificationUseCase;
import es.codeurjc.students.trainfyre.notifications.application.port.out.EmailSenderPort;
import es.codeurjc.students.trainfyre.notifications.domain.NotificationRequested;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class SendNotificationService implements SendNotificationUseCase {

    private final EmailSenderPort sender;

    @CommandHandler
    @Override
    public Void execute(NotificationRequested input) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
