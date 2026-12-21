package es.codeurjc.students.trainfyre.notifications.application;

import es.codeurjc.students.trainfyre.notifications.application.port.in.SendNotificationUseCase;
import es.codeurjc.students.trainfyre.notifications.application.port.out.EmailDeliveryException;
import es.codeurjc.students.trainfyre.notifications.application.port.out.EmailSenderPort;
import es.codeurjc.students.trainfyre.notifications.application.service.SendNotificationService;
import es.codeurjc.students.trainfyre.notifications.domain.Email;
import es.codeurjc.students.trainfyre.notifications.domain.EmailAddress;
import es.codeurjc.students.trainfyre.notifications.domain.Message;
import es.codeurjc.students.trainfyre.notifications.domain.NotificationRequested;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class SendNotificationServiceTest {

    private static final EmailAddress ANA = new EmailAddress("ana@example.com");
    private static final EmailAddress LUIS = new EmailAddress("luis@example.com");
    private static final EmailAddress EVA = new EmailAddress("eva@example.com");
    private static final Message MESSAGE = new Message("Incidencia en la línea 27", "Avería en la línea 27.");

    @Mock
    private EmailSenderPort sender;
    private SendNotificationUseCase sendNotificationUseCase;

    @BeforeEach
    void setUp() {
        sendNotificationUseCase = new SendNotificationService(sender);
    }

    @Test
    void shouldSendOneEmailWithTheMessageToEachRecipient() {
        sendNotificationUseCase.execute(new NotificationRequested(Set.of(ANA, LUIS, EVA), MESSAGE));

        ArgumentCaptor<Email> captor = ArgumentCaptor.forClass(Email.class);
        verify(sender, times(3)).send(captor.capture());
        assertThat(captor.getAllValues()).containsExactlyInAnyOrder(
                new Email(ANA, MESSAGE), new Email(LUIS, MESSAGE), new Email(EVA, MESSAGE));
    }

    @Test
    void shouldKeepSendingToTheOtherRecipientsWhenTheEmailOfOneCannotBeDelivered() {
        doAnswer(invocation -> {
            if (invocation.<Email>getArgument(0).to().equals(LUIS)) throw new EmailDeliveryException("rejected", null);
            return null;
        }).when(sender).send(any(Email.class));

        assertThatCode(() -> sendNotificationUseCase.execute(new NotificationRequested(Set.of(ANA, LUIS, EVA), MESSAGE)))
                .doesNotThrowAnyException();

        verify(sender).send(new Email(ANA, MESSAGE));
        verify(sender).send(new Email(EVA, MESSAGE));
    }

    @Test
    void shouldLetFailuresThatAreNotDeliveryFailuresReachTheCaller() {
        IllegalStateException failure = new IllegalStateException("unexpected");
        doThrow(failure).when(sender).send(new Email(ANA, MESSAGE));

        assertThatThrownBy(() -> sendNotificationUseCase.execute(new NotificationRequested(Set.of(ANA), MESSAGE)))
                .isSameAs(failure);
    }

    @Test
    void shouldRejectNullRequestWithoutSending() {
        assertThatThrownBy(() -> sendNotificationUseCase.execute(null)).isInstanceOf(NullPointerException.class);

        verifyNoInteractions(sender);
    }
}
