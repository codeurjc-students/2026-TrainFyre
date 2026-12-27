package es.codeurjc.students.trainfyre.users.infrastructure.adapter.out.event;

import es.codeurjc.students.trainfyre.users.domain.event.UserDeleted;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class SpringUserDeletionPublisherTest {

    private final ApplicationEventPublisher eventPublisher = mock(ApplicationEventPublisher.class);
    private final SpringUserDeletionPublisher publisher = new SpringUserDeletionPublisher(eventPublisher);

    @Test
    void shouldPublishTheDeletionItselfAsTheEvent() {
        UserDeleted deleted = new UserDeleted(UUID.randomUUID());

        publisher.publish(deleted);

        verify(eventPublisher).publishEvent((Object) deleted);
    }

    @Test
    void shouldRejectANullEventWithoutPublishing() {
        assertThatThrownBy(() -> publisher.publish(null)).isInstanceOf(NullPointerException.class);

        verifyNoInteractions(eventPublisher);
    }
}
