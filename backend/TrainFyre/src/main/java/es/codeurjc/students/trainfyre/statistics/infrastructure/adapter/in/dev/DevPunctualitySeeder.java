package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.dev;

import es.codeurjc.students.trainfyre.network.domain.event.TransportMapSynchronized;
import es.codeurjc.students.trainfyre.statistics.application.port.out.LineServiceDayPort;
import es.codeurjc.students.trainfyre.statistics.domain.ServiceDetailRetention;
import lombok.AllArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.Clock;

/** Development data only: the past days of the trains, which a fresh development database does not have. */
@Component
@Profile("dev")
@AllArgsConstructor
public class DevPunctualitySeeder {

    static final int DAYS = 62;

    private final LineServiceDayPort lineServiceDayPort;
    private final ServiceDetailRetention retention;
    private final Clock clock;

    @EventListener
    public void onTransportMapSynchronized(TransportMapSynchronized event) {
        // Nothing yet.
    }
}
