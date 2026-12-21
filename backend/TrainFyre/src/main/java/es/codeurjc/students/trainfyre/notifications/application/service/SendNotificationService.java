package es.codeurjc.students.trainfyre.notifications.application.service;

import es.codeurjc.students.trainfyre.notifications.application.port.in.SendNotificationUseCase;
import es.codeurjc.students.trainfyre.notifications.application.port.out.EmailDeliveryException;
import es.codeurjc.students.trainfyre.notifications.application.port.out.EmailSenderPort;
import es.codeurjc.students.trainfyre.notifications.domain.Email;
import es.codeurjc.students.trainfyre.notifications.domain.EmailAddress;
import es.codeurjc.students.trainfyre.notifications.domain.NotificationRequested;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Slf4j
@Service
@AllArgsConstructor
public class SendNotificationService implements SendNotificationUseCase {

    private final EmailSenderPort sender;

    @CommandHandler
    @Override
    public Void execute(NotificationRequested input) {
        Objects.requireNonNull(input, "notification request should not be null");

        for (EmailAddress recipient : input.recipients()) {
            try {
                sender.send(new Email(recipient, input.message()));
            } catch (EmailDeliveryException e) {
                log.warn("Notification \"{}\" could not be delivered to one recipient", input.message().subject(), e);
            }
        }

        return null;
    }
}
