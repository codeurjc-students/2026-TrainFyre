package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.out.event;

import es.codeurjc.students.trainfyre.ingest.application.port.out.NetworkMapReportPublisherPort;
import es.codeurjc.students.trainfyre.ingest.domain.NetworkMapReported;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import static es.codeurjc.students.trainfyre.ingest.NetworkMapReportedTestBuilder.aNetworkMapReported;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class SpringNetworkMapReportPublisherTest {

    @Mock
    private ApplicationEventPublisher eventPublisher;
    private NetworkMapReportPublisherPort publisher;

    @BeforeEach
    void setUp() {
        publisher = new SpringNetworkMapReportPublisher(eventPublisher);
    }

    @Test
    void shouldPublishTheReportItselfAsTheEvent() {
        NetworkMapReported report = aNetworkMapReported().build();

        publisher.publish(report);

        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(eventPublisher).publishEvent(captor.capture());
        assertThat(captor.getValue()).isSameAs(report);
    }

    @Test
    void shouldRejectNullReportWithoutPublishing() {
        assertThatThrownBy(() -> publisher.publish(null)).isInstanceOf(NullPointerException.class);

        verifyNoInteractions(eventPublisher);
    }

    @Test
    void shouldLetFailuresOfTheListenersReachTheCaller() {
        NetworkMapReported report = aNetworkMapReported().build();
        IllegalStateException failure = new IllegalStateException("a listener failed");
        doThrow(failure).when(eventPublisher).publishEvent(report);

        assertThatThrownBy(() -> publisher.publish(report)).isSameAs(failure);
    }
}
