package es.codeurjc.students.trainfyre.network.infrastructure.adapter.out.event;

import es.codeurjc.students.trainfyre.network.application.port.out.MapChangePublisherPort;
import es.codeurjc.students.trainfyre.network.domain.event.SynchronizedLine;
import es.codeurjc.students.trainfyre.network.domain.event.TransportMapRemoved;
import es.codeurjc.students.trainfyre.network.domain.event.TransportMapSynchronized;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class SpringMapChangePublisherTest {

    private static final UUID MAP_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final TransportMapSynchronized SYNCHRONIZED = new TransportMapSynchronized(
            MAP_ID, "renfe", "madrid", "Madrid", ZoneId.of("Europe/Madrid"), List.of(new SynchronizedLine(1L, "C1", "C1")));
    private static final TransportMapRemoved REMOVED = new TransportMapRemoved(MAP_ID);

    @Mock
    private ApplicationEventPublisher eventPublisher;
    private MapChangePublisherPort publisher;

    @BeforeEach
    void setUp() {
        publisher = new SpringMapChangePublisher(eventPublisher);
    }

    @Test
    void shouldPublishTheSynchronizedMapItselfAsTheEvent() {
        publisher.publishSynchronized(SYNCHRONIZED);

        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(eventPublisher).publishEvent(captor.capture());
        assertThat(captor.getValue()).isSameAs(SYNCHRONIZED);
    }

    @Test
    void shouldPublishTheRemovalItselfAsTheEvent() {
        publisher.publishRemoved(REMOVED);

        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(eventPublisher).publishEvent(captor.capture());
        assertThat(captor.getValue()).isSameAs(REMOVED);
    }

    @Test
    void shouldRejectNullEventsWithoutPublishing() {
        assertThatThrownBy(() -> publisher.publishSynchronized(null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> publisher.publishRemoved(null)).isInstanceOf(NullPointerException.class);

        verifyNoInteractions(eventPublisher);
    }

    @Test
    void shouldLetFailuresOfTheListenersReachTheCaller() {
        IllegalStateException failure = new IllegalStateException("a listener failed");
        doThrow(failure).when(eventPublisher).publishEvent(SYNCHRONIZED);
        doThrow(failure).when(eventPublisher).publishEvent(REMOVED);

        assertThatThrownBy(() -> publisher.publishSynchronized(SYNCHRONIZED)).isSameAs(failure);
        assertThatThrownBy(() -> publisher.publishRemoved(REMOVED)).isSameAs(failure);
    }
}
