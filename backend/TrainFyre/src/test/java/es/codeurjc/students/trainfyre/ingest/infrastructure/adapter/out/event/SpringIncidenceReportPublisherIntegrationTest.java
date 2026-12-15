package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.out.event;

import es.codeurjc.students.trainfyre.ingest.application.port.out.IncidenceReportPublisherPort;
import es.codeurjc.students.trainfyre.ingest.domain.IncidenceReported;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.ArrayList;
import java.util.List;

import static es.codeurjc.students.trainfyre.ingest.IncidenceReportedTestBuilder.anIncidenceReported;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Checks, with a real Spring event mechanism and no database, that a published report reaches the listeners
 * of other modules in the same thread and that their failures come back to the publisher.
 */
@SpringJUnitConfig
class SpringIncidenceReportPublisherIntegrationTest {

    private static final String FAILING_EXTERNAL_ID = "makes-the-listener-fail";

    @Configuration
    static class Config {

        @Bean
        SpringIncidenceReportPublisher publisher(ApplicationEventPublisher events) {
            return new SpringIncidenceReportPublisher(events);
        }

        @Bean
        RecordingListener listener() {
            return new RecordingListener();
        }
    }

    static class RecordingListener {

        private final List<IncidenceReported> received = new ArrayList<>();
        private Thread thread;

        @EventListener
        void on(IncidenceReported report) {
            if (FAILING_EXTERNAL_ID.equals(report.externalId())) {
                throw new IllegalStateException("the listener cannot process " + report.externalId());
            }
            received.add(report);
            thread = Thread.currentThread();
        }
    }

    @Autowired
    private IncidenceReportPublisherPort publisher;
    @Autowired
    private RecordingListener listener;

    @BeforeEach
    void clearListener() {
        listener.received.clear();
        listener.thread = null;
    }

    @Test
    void shouldDeliverTheReportToTheListenersInTheSameThread() {
        IncidenceReported report = anIncidenceReported().build();

        publisher.publish(report);

        assertThat(listener.received).containsExactly(report);
        assertThat(listener.thread).isSameAs(Thread.currentThread());
    }

    @Test
    void shouldDeliverEveryReportInThePublishedOrder() {
        IncidenceReported first = anIncidenceReported().withExternalId("ext-1").build();
        IncidenceReported second = anIncidenceReported().withExternalId("ext-2").build();

        publisher.publish(first);
        publisher.publish(second);

        assertThat(listener.received).containsExactly(first, second);
    }

    @Test
    void shouldLetTheFailureOfAListenerReachThePublisher() {
        IncidenceReported report = anIncidenceReported().withExternalId(FAILING_EXTERNAL_ID).build();

        assertThatThrownBy(() -> publisher.publish(report))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining(FAILING_EXTERNAL_ID);
    }
}
