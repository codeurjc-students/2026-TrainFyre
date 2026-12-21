package es.codeurjc.students.trainfyre.users.infrastructure.adapter.out.mail;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.users.application.port.out.AccountMailPort;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * Writes the account emails in Spanish and hands them to the notifications module as a
 * {@code NotificationRequested} event. The link points at the confirmation page of the app under
 * {@code trainfyre.public-url}. The event is published in a transaction, so it is delivered once it commits.
 */
@SecondaryAdapter
@Component
public class NotificationAccountMailAdapter implements AccountMailPort {

    private final ApplicationEventPublisher eventPublisher;
    private final String publicUrl;

    public NotificationAccountMailAdapter(ApplicationEventPublisher eventPublisher,
                                          @Value("${trainfyre.public-url}") String publicUrl) {
        this.eventPublisher = eventPublisher;
        this.publicUrl = publicUrl;
    }

    @Override
    public void sendEmailConfirmation(EmailAddress to, String token, ConfirmationPurpose purpose) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
