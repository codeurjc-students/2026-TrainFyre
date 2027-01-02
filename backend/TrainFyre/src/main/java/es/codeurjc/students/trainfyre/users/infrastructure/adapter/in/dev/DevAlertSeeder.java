package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.dev;

import es.codeurjc.students.trainfyre.network.domain.event.TransportMapSynchronized;
import es.codeurjc.students.trainfyre.users.application.port.out.UserPort;
import lombok.AllArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.Clock;

/** Development data only: the alerts of the account of Alice. */
@Component
@Profile("dev")
@AllArgsConstructor
public class DevAlertSeeder {

    private final UserPort userPort;
    private final Clock clock;

    @EventListener
    public void onTransportMapSynchronized(TransportMapSynchronized event) {
        // Nothing yet.
    }
}
