package es.codeurjc.students.trainfyre.images;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.images.application.port.out.ImagePort;
import es.codeurjc.students.trainfyre.images.infrastructure.adapter.in.scheduling.AvatarDeletionRetryScheduler;
import es.codeurjc.students.trainfyre.security.domain.AuthenticatedUser;
import es.codeurjc.students.trainfyre.security.domain.Role;
import es.codeurjc.students.trainfyre.users.application.port.in.DeleteUserUseCase;
import es.codeurjc.students.trainfyre.users.application.port.in.PurgeUnconfirmedUsersUseCase;
import es.codeurjc.students.trainfyre.users.application.port.in.command.DeleteUserCommand;
import es.codeurjc.students.trainfyre.users.application.port.out.UserPort;
import es.codeurjc.students.trainfyre.users.domain.LinkToken;
import es.codeurjc.students.trainfyre.users.domain.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Duration;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

/**
 * The avatar of an account goes away with it, with the real application context: the users module deletes the account
 * and the images module, told by an event, the picture.
 */
@SpringBootTest
class DeletedAccountAvatarIntegrationTest {

    private static final long TIMEOUT_MILLIS = Duration.ofSeconds(15).toMillis();

    @Autowired
    private UserPort userPort;

    @Autowired
    private DeleteUserUseCase deleteUser;

    @Autowired
    private PurgeUnconfirmedUsersUseCase purgeUnconfirmedUsers;

    @Autowired
    private AvatarDeletionRetryScheduler retryScheduler;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private ImagePort imagePort;

    @Test
    void shouldDeleteTheAvatarOfAnAccountThatItsOwnerDeletes() {
        UUID id = givenAnAccountRegisteredAt(Instant.now());

        deleteUser.execute(new DeleteUserCommand(new AuthenticatedUser(id, Set.of(Role.USER)), id));

        verify(imagePort, timeout(TIMEOUT_MILLIS)).delete(id);
    }

    @Test
    void shouldDeleteTheAvatarOfAnAccountThatWasNotConfirmedInTime() {
        Instant now = Instant.now();
        UUID id = givenAnAccountRegisteredAt(now.minus(Duration.ofHours(25)));

        purgeUnconfirmedUsers.execute(now);

        verify(imagePort, timeout(TIMEOUT_MILLIS)).delete(id);
    }

    @Test
    void shouldDeleteTheAvatarLaterWhenTheStorageFailsAndThenForgetTheAccount() {
        UUID id = givenAnAccountRegisteredAt(Instant.now());
        doThrow(new IllegalStateException("the storage is down")).doNothing().when(imagePort).delete(id);
        deleteUser.execute(new DeleteUserCommand(new AuthenticatedUser(id, Set.of(Role.USER)), id));
        verify(imagePort, timeout(TIMEOUT_MILLIS)).delete(id);
        assertThat(pendingEventsAbout(id)).isEqualTo(1);

        await().atMost(Duration.ofMillis(TIMEOUT_MILLIS)).untilAsserted(() -> {
            retryScheduler.retry();
            assertThat(pendingEventsAbout(id)).isZero();
        });

        verify(imagePort, atLeast(2)).delete(id);
    }

    private int pendingEventsAbout(UUID id) {
        return jdbcTemplate.queryForObject(
                "select count(*) from event_publication where serialized_event like ?", Integer.class, "%" + id + "%");
    }

    private UUID givenAnAccountRegisteredAt(Instant instant) {
        User user = User.register(new EmailAddress("avatar-" + UUID.randomUUID() + "@trainfyre.test"),
                "encoded-password", LinkToken.hashOf(UUID.randomUUID().toString()), instant);
        userPort.save(user);
        return user.getId();
    }
}
