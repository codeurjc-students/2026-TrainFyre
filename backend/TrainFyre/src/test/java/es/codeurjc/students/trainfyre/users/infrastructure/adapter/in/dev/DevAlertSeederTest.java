package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.dev;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.network.domain.event.SynchronizedLine;
import es.codeurjc.students.trainfyre.network.domain.event.TransportMapSynchronized;
import es.codeurjc.students.trainfyre.users.application.port.out.UserPort;
import es.codeurjc.students.trainfyre.users.domain.AlertSubscription;
import es.codeurjc.students.trainfyre.security.domain.Role;
import es.codeurjc.students.trainfyre.users.domain.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static es.codeurjc.students.trainfyre.users.UserFixtures.CLOCK;
import static es.codeurjc.students.trainfyre.users.UserFixtures.CONFIRMED;
import static es.codeurjc.students.trainfyre.users.UserFixtures.NOW;
import static es.codeurjc.students.trainfyre.users.UserFixtures.passwordOf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DevAlertSeederTest {

    private static final EmailAddress ALICE = new EmailAddress("alice@trainfyre.test");
    private static final TransportMapSynchronized RENFE_MADRID = mapOf("renfe", "10",
            new SynchronizedLine(1L, "C1", "C1"), new SynchronizedLine(4L, "C4", "C4"), new SynchronizedLine(9L, "C9", "C9"));

    @Mock
    private UserPort userPort;
    private final User alice = User.reconstitute(UUID.randomUUID(), 0L, ALICE, passwordOf("hash"), Set.of(Role.USER), List.of(), CONFIRMED);
    private DevAlertSeeder seeder;

    @BeforeEach
    void setUp() {
        seeder = new DevAlertSeeder(userPort, CLOCK);
        lenient().when(userPort.findByEmail(ALICE)).thenReturn(Optional.of(alice));
    }

    private static TransportMapSynchronized mapOf(String provider, String externalId, SynchronizedLine... lines) {
        return new TransportMapSynchronized(UUID.randomUUID(), provider, externalId, "Madrid", ZoneId.of("Europe/Madrid"), List.of(lines));
    }

    @Test
    void shouldFollowSomeLinesOfRenfeWithTheAccountOfAlice() {
        seeder.onTransportMapSynchronized(RENFE_MADRID);

        verify(userPort).save(alice);
        assertThat(alice.getAlertSubscriptions()).singleElement().satisfies(alert -> {
            assertThat(alert.lines()).containsExactlyInAnyOrder(1L, 4L);
            assertThat(alert.expiration()).isAfter(NOW);
        });
    }

    @Test
    void shouldFollowALineOfEachOperator() {
        seeder.onTransportMapSynchronized(mapOf("metro-madrid", "madrid", new SynchronizedLine(20L, "L1", "L1")));
        seeder.onTransportMapSynchronized(mapOf("emt-madrid", "madrid", new SynchronizedLine(30L, "027", "27")));

        assertThat(alice.getAlertSubscriptions()).extracting(AlertSubscription::lines).containsExactly(Set.of(20L), Set.of(30L));
    }

    @Test
    void shouldNotFollowTheLinesOfAnotherMap() {
        seeder.onTransportMapSynchronized(mapOf("renfe", "20", new SynchronizedLine(5L, "C1", "C1")));

        verify(userPort, never()).save(any());
    }

    @Test
    void shouldNotFollowTwiceTheLinesOfAMapThatChanges() {
        seeder.onTransportMapSynchronized(RENFE_MADRID);
        seeder.onTransportMapSynchronized(RENFE_MADRID);

        assertThat(alice.getAlertSubscriptions()).hasSize(1);
    }

    @Test
    void shouldDoNothingWhenTheAccountDoesNotExist() {
        when(userPort.findByEmail(ALICE)).thenReturn(Optional.empty());

        seeder.onTransportMapSynchronized(RENFE_MADRID);

        verify(userPort, never()).save(any());
    }
}
