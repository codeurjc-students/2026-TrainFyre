package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.dev;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.network.domain.event.SynchronizedLine;
import es.codeurjc.students.trainfyre.network.domain.event.TransportMapSynchronized;
import es.codeurjc.students.trainfyre.users.application.port.out.UserPort;
import es.codeurjc.students.trainfyre.users.domain.AlertSubscription;
import es.codeurjc.students.trainfyre.users.domain.User;
import lombok.AllArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalTime;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Development data only. The week of an account, and the emails of its alerts, need an account that follows lines. When it learns
 * of a map, this makes the one of Alice follow the lines of {@link #FOLLOWED}: some with a score, and one of each operator that
 * does not say where its vehicles are.
 * <p>
 * It is a development tool and not an adapter of the system, so it uses the port of the users directly.
 */
@Component
@Profile("dev")
@AllArgsConstructor
public class DevAlertSeeder {

    private static final EmailAddress ALICE = new EmailAddress("alice@trainfyre.test");
    private static final Map<DataSource, Set<String>> FOLLOWED = Map.of(
            new DataSource("renfe", "10"), Set.of("C1", "C4", "C5"),
            new DataSource("metro-madrid", "madrid"), Set.of("L1"),
            new DataSource("emt-madrid", "madrid"), Set.of("027"));
    private static final Duration LASTING = Duration.ofDays(365);

    private final UserPort userPort;
    private final Clock clock;

    @EventListener
    public void onTransportMapSynchronized(TransportMapSynchronized event) {
        Set<String> followed = FOLLOWED.getOrDefault(new DataSource(event.provider(), event.externalId()), Set.of());
        Set<Long> lines = event.lines().stream().filter(line -> followed.contains(line.externalId()))
                .map(SynchronizedLine::lineId).collect(Collectors.toSet());
        if (lines.isEmpty()) return;

        userPort.findByEmail(ALICE).filter(alice -> !follows(alice, lines)).ifPresent(alice -> {
            alice.addAlertSubscription(new AlertSubscription(lines, LocalTime.of(6, 0), LocalTime.of(23, 30), event.timezone(),
                    EnumSet.allOf(DayOfWeek.class), clock.instant().plus(LASTING)));
            userPort.save(alice);
        });
    }

    private static boolean follows(User user, Set<Long> lines) {
        return user.getAlertSubscriptions().stream().anyMatch(alert -> !Collections.disjoint(alert.lines(), lines));
    }
}
