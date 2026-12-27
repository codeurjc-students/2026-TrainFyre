package es.codeurjc.students.trainfyre.trips.infrastructure.adapter.out.event;

import es.codeurjc.students.trainfyre.trips.application.port.out.LineServiceDayPublisherPort;
import es.codeurjc.students.trainfyre.trips.domain.event.LineServiceDaySynchronized;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * Publishes the days of the lines as Spring events, which the listeners of the other modules receive in the thread of the caller.
 */
@Component
@SecondaryAdapter
@AllArgsConstructor
public class SpringLineServiceDayPublisher implements LineServiceDayPublisherPort {

    private final ApplicationEventPublisher eventPublisher;

    @Override
    public void publish(LineServiceDaySynchronized day) {
        Objects.requireNonNull(day, "day should not be null");
        eventPublisher.publishEvent(day);
    }
}
