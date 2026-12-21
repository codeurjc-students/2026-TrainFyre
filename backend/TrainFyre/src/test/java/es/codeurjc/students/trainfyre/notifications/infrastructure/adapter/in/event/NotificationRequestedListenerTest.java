package es.codeurjc.students.trainfyre.notifications.infrastructure.adapter.in.event;

import es.codeurjc.students.trainfyre.notifications.application.port.in.SendNotificationUseCase;
import es.codeurjc.students.trainfyre.notifications.domain.EmailAddress;
import es.codeurjc.students.trainfyre.notifications.domain.Message;
import es.codeurjc.students.trainfyre.notifications.domain.NotificationRequested;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.modulith.events.ApplicationModuleListener;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class NotificationRequestedListenerTest {

    private static final NotificationRequested EVENT = new NotificationRequested(
            Set.of(new EmailAddress("ana@example.com")), new Message("Incidencia en la línea 27", "Avería en la línea 27."));

    @Mock
    private SendNotificationUseCase sendNotificationUseCase;
    private NotificationRequestedListener listener;

    @BeforeEach
    void setUp() {
        listener = new NotificationRequestedListener(sendNotificationUseCase);
    }

    @Test
    void shouldSendTheRequestedNotification() {
        listener.onNotificationRequested(EVENT);

        verify(sendNotificationUseCase).execute(EVENT);
    }

    @Test
    void shouldLetTheFailuresOfTheSendingReachTheEventRegistry() {
        IllegalStateException failure = new IllegalStateException("the sending failed");
        doThrow(failure).when(sendNotificationUseCase).execute(EVENT);

        assertThatThrownBy(() -> listener.onNotificationRequested(EVENT)).isSameAs(failure);
    }

    @Test
    void shouldRejectNullEventWithoutSending() {
        assertThatThrownBy(() -> listener.onNotificationRequested(null)).isInstanceOf(NullPointerException.class);

        verifyNoInteractions(sendNotificationUseCase);
    }

    @Test
    void shouldListenAfterThePublisherCommitsWithAMethodSpringCanInvokeThroughAProxy() throws NoSuchMethodException {
        Method method = NotificationRequestedListener.class.getDeclaredMethod("onNotificationRequested", NotificationRequested.class);

        assertThat(method.getAnnotation(ApplicationModuleListener.class)).isNotNull();
        assertThat(Modifier.isPrivate(method.getModifiers())).isFalse();
    }
}
