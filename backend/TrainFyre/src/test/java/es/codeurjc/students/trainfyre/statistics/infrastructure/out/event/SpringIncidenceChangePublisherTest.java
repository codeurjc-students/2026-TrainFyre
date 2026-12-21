package es.codeurjc.students.trainfyre.statistics.infrastructure.out.event;

import es.codeurjc.students.trainfyre.statistics.domain.event.IncidenceChanged;
import es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.event.SpringIncidenceChangePublisher;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.annotation.Transactional;

import static es.codeurjc.students.trainfyre.statistics.IncidenceTestBuilder.anIncidence;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class SpringIncidenceChangePublisherTest {

    private final ApplicationEventPublisher eventPublisher = mock(ApplicationEventPublisher.class);
    private final SpringIncidenceChangePublisher publisher = new SpringIncidenceChangePublisher(eventPublisher);

    @Test
    void shouldPublishTheChangeAsAnApplicationEvent() {
        IncidenceChanged event = IncidenceChanged.of(anIncidence().build(), 0L);

        publisher.publish(event);

        verify(eventPublisher).publishEvent(event);
    }

    @Test
    void shouldRejectANullChange() {
        assertThatThrownBy(() -> publisher.publish(null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldPublishInATransactionSoTheListenersAfterTheCommitReceiveIt() throws NoSuchMethodException {
        var method = SpringIncidenceChangePublisher.class.getMethod("publish", IncidenceChanged.class);

        assertThat(method.isAnnotationPresent(Transactional.class)).isTrue();
    }
}
