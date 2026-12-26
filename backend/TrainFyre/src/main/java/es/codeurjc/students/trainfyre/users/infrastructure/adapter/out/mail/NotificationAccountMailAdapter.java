package es.codeurjc.students.trainfyre.users.infrastructure.adapter.out.mail;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.notifications.domain.Message;
import es.codeurjc.students.trainfyre.notifications.domain.NotificationRequested;
import es.codeurjc.students.trainfyre.users.application.port.out.AccountMailPort;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Set;

/**
 * Writes the account emails in Spanish and hands them to the notifications module as a
 * {@code NotificationRequested} event. The link points at the confirmation page of the app under
 * {@code trainfyre.public-url}. The event is published in a transaction, so it is delivered once it commits.
 */
@SecondaryAdapter
@Component
public class NotificationAccountMailAdapter implements AccountMailPort {

    private static final String CONFIRMATION_PAGE = "/confirmar-correo?token=";

    private static final String NEW_ACCOUNT_BODY = """
            Hola:

            Gracias por crear tu cuenta en TrainFyre. Para recibir avisos de incidencias en tus líneas, \
            confirma tu correo con este enlace:

            %s

            El enlace caduca en 24 horas. Si no confirmas tu correo en ese plazo, borraremos la cuenta.

            Si no has creado esta cuenta, ignora este mensaje.

            TrainFyre
            """;

    private static final String EMAIL_CHANGE_BODY = """
            Hola:

            Has pedido usar este correo en tu cuenta de TrainFyre. Confírmalo con este enlace:

            %s

            El enlace caduca en 24 horas. Hasta que lo confirmes, los avisos seguirán llegando a tu correo anterior.

            Si no lo has pedido tú, ignora este mensaje.

            TrainFyre
            """;

    private final ApplicationEventPublisher eventPublisher;
    private final String publicUrl;

    public NotificationAccountMailAdapter(ApplicationEventPublisher eventPublisher,
                                          @Value("${trainfyre.public-url}") String publicUrl) {
        this.eventPublisher = eventPublisher;
        this.publicUrl = publicUrl.endsWith("/") ? publicUrl.substring(0, publicUrl.length() - 1) : publicUrl;
    }

    @Override
    @Transactional
    public void sendEmailConfirmation(EmailAddress to, String token, ConfirmationPurpose purpose) {
        String link = publicUrl + CONFIRMATION_PAGE + URLEncoder.encode(token, StandardCharsets.UTF_8);
        Message message = switch (purpose) {
            case NEW_ACCOUNT -> new Message("Confirma tu correo en TrainFyre", NEW_ACCOUNT_BODY.formatted(link));
            case EMAIL_CHANGE -> new Message("Confirma tu nuevo correo en TrainFyre", EMAIL_CHANGE_BODY.formatted(link));
        };
        eventPublisher.publishEvent(new NotificationRequested(Set.of(to), message));
    }

    @Override
    @Transactional
    public void sendPasswordRecovery(EmailAddress to, String token) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
