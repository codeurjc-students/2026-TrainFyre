package es.codeurjc.students.trainfyre.trips.infrastructure.adapter.out.event;

import es.codeurjc.students.trainfyre.common.domain.LineSource;
import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.trips.domain.event.LineServiceDaySynchronized;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

import java.util.List;

import static es.codeurjc.students.trainfyre.trips.TripTestBuilder.MONDAY;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class SpringLineServiceDayPublisherTest {

    private final ApplicationEventPublisher eventPublisher = mock(ApplicationEventPublisher.class);
    private final SpringLineServiceDayPublisher publisher = new SpringLineServiceDayPublisher(eventPublisher);

    @Test
    void shouldPublishTheDayItselfAsTheEvent() {
        LineServiceDaySynchronized day = new LineServiceDaySynchronized(new LineSource(new DataSource("renfe", "10"), "C5"), MONDAY, List.of());

        publisher.publish(day);

        verify(eventPublisher).publishEvent(day);
    }

    @Test
    void shouldRejectANullDayWithoutPublishing() {
        assertThatThrownBy(() -> publisher.publish(null)).isInstanceOf(NullPointerException.class);

        verifyNoInteractions(eventPublisher);
    }
}
