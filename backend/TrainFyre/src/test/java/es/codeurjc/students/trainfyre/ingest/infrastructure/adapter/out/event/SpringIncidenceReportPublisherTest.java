package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.out.event;

import es.codeurjc.students.trainfyre.ingest.application.port.out.IncidenceReportPublisherPort;
import es.codeurjc.students.trainfyre.ingest.domain.IncidenceReported;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import static es.codeurjc.students.trainfyre.ingest.IncidenceReportedTestBuilder.anIncidenceReported;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class SpringIncidenceReportPublisherTest {

    @Mock
    private ApplicationEventPublisher eventPublisher;
    private IncidenceReportPublisherPort publisher;

    @BeforeEach
    void setUp() {
        publisher = new SpringIncidenceReportPublisher(eventPublisher);
    }

    @Test
    void shouldPublishTheReportItselfAsTheEvent() {
        IncidenceReported report = anIncidenceReported().build();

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
        IncidenceReported report = anIncidenceReported().build();
        IllegalStateException failure = new IllegalStateException("a listener failed");
        doThrow(failure).when(eventPublisher).publishEvent(report);

        assertThatThrownBy(() -> publisher.publish(report)).isSameAs(failure);
    }
}
