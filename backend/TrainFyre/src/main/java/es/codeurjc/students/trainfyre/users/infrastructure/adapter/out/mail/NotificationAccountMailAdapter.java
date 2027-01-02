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
 * {@code NotificationRequested} event. The links point at the pages of the app under
 * {@code trainfyre.public-url}. The event is published in a transaction, so it is delivered once it commits.
 */
@SecondaryAdapter
@Component
public class NotificationAccountMailAdapter implements AccountMailPort {

    // After the #, which the browser keeps and does not send when it asks for the page, so the token is in no log.
    private static final String CONFIRMATION_PAGE = "/confirmar-correo#token=";
    private static final String RECOVERY_PAGE = "/nueva-contrasena#token=";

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

    private static final String RECOVERY_BODY = """
            Hola:

            Has pedido recuperar tu contraseña de TrainFyre. Elige una nueva con este enlace:

            %s

            El enlace caduca en 30 minutos y solo se puede usar una vez. Al cambiar la contraseña se cierran las \
            sesiones que tengas abiertas.

            Si no lo has pedido tú, ignora este mensaje: tu contraseña sigue siendo la misma.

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
        String link = link(CONFIRMATION_PAGE, token);
        Message message = switch (purpose) {
            case NEW_ACCOUNT -> new Message("Confirma tu correo en TrainFyre", NEW_ACCOUNT_BODY.formatted(link));
            case EMAIL_CHANGE -> new Message("Confirma tu nuevo correo en TrainFyre", EMAIL_CHANGE_BODY.formatted(link));
        };
        eventPublisher.publishEvent(new NotificationRequested(Set.of(to), message));
    }

    @Override
    @Transactional
    public void sendPasswordRecovery(EmailAddress to, String token) {
        String body = RECOVERY_BODY.formatted(link(RECOVERY_PAGE, token));
        eventPublisher.publishEvent(new NotificationRequested(Set.of(to), new Message("Elige una contraseña nueva en TrainFyre", body)));
    }

    private String link(String page, String token) {
        return publicUrl + page + URLEncoder.encode(token, StandardCharsets.UTF_8);
    }
}
