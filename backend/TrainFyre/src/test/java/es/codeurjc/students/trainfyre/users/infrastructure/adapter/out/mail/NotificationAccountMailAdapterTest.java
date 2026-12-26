package es.codeurjc.students.trainfyre.users.infrastructure.adapter.out.mail;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.notifications.domain.NotificationRequested;
import es.codeurjc.students.trainfyre.users.application.port.out.AccountMailPort.ConfirmationPurpose;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class NotificationAccountMailAdapterTest {

    private static final EmailAddress TO = new EmailAddress("pablo@trainfyre.test");
    private static final String TOKEN = "abc_DEF-123";
    private static final String LINK = "https://trainfyre.test/confirmar-correo?token=" + TOKEN;

    private final ApplicationEventPublisher eventPublisher = mock(ApplicationEventPublisher.class);
    private final NotificationAccountMailAdapter adapter =
            new NotificationAccountMailAdapter(eventPublisher, "https://trainfyre.test");

    @Test
    void shouldAskANewAccountToConfirmItsAddressWithin24HoursOrLoseIt() {
        NotificationRequested sent = send(adapter, ConfirmationPurpose.NEW_ACCOUNT, TOKEN);

        assertThat(sent.recipients()).isEqualTo(Set.of(TO));
        assertThat(sent.message().subject()).isEqualTo("Confirma tu correo en TrainFyre");
        assertThat(sent.message().body())
                .contains(LINK)
                .contains("24 horas")
                .contains("borraremos la cuenta")
                .contains("Si no has creado esta cuenta, ignora este mensaje.");
    }

    @Test
    void shouldTellAnAccountChangingItsAddressThatTheOldOneIsKeptUntilConfirmed() {
        NotificationRequested sent = send(adapter, ConfirmationPurpose.EMAIL_CHANGE, TOKEN);

        assertThat(sent.recipients()).isEqualTo(Set.of(TO));
        assertThat(sent.message().subject()).isEqualTo("Confirma tu nuevo correo en TrainFyre");
        assertThat(sent.message().body())
                .contains(LINK)
                .contains("24 horas")
                .contains("correo anterior")
                .contains("Si no lo has pedido tú, ignora este mensaje.");
    }

    @ParameterizedTest(name = "public url {0}")
    @ValueSource(strings = {"https://trainfyre.test", "https://trainfyre.test/"})
    void shouldJoinThePublicUrlAndThePageWithASingleSlash(String publicUrl) {
        var withUrl = new NotificationAccountMailAdapter(eventPublisher, publicUrl);

        assertThat(send(withUrl, ConfirmationPurpose.NEW_ACCOUNT, TOKEN).message().body()).contains(LINK);
    }

    @Test
    void shouldEncodeTheTokenForTheUrl() {
        assertThat(send(adapter, ConfirmationPurpose.NEW_ACCOUNT, "a+b/c=").message().body())
                .contains("/confirmar-correo?token=a%2Bb%2Fc%3D");
    }

    @Test
    void shouldPublishInATransactionSoTheEmailLeavesOnceItCommits() throws NoSuchMethodException {
        var method = NotificationAccountMailAdapter.class.getMethod("sendEmailConfirmation",
                EmailAddress.class, String.class, ConfirmationPurpose.class);

        assertThat(method.isAnnotationPresent(Transactional.class)).isTrue();
    }

    @Test
    void shouldSendTheLinkToChooseAnotherPasswordAndSayHowLongItLasts() {
        adapter.sendPasswordRecovery(TO, "a+b/c=");

        ArgumentCaptor<NotificationRequested> event = ArgumentCaptor.forClass(NotificationRequested.class);
        verify(eventPublisher).publishEvent(event.capture());
        assertThat(event.getValue().recipients()).isEqualTo(Set.of(TO));
        assertThat(event.getValue().message().subject()).isEqualTo("Elige una contraseña nueva en TrainFyre");
        assertThat(event.getValue().message().body())
                .contains("https://trainfyre.test/nueva-contrasena?token=a%2Bb%2Fc%3D")
                .contains("30 minutos")
                .contains("Si no lo has pedido tú, ignora este mensaje: tu contraseña sigue siendo la misma.");
    }

    private NotificationRequested send(NotificationAccountMailAdapter sender, ConfirmationPurpose purpose,
                                       String token) {
        sender.sendEmailConfirmation(TO, token, purpose);

        ArgumentCaptor<NotificationRequested> event = ArgumentCaptor.forClass(NotificationRequested.class);
        verify(eventPublisher).publishEvent(event.capture());
        return event.getValue();
    }
}
