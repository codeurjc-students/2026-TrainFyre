package es.codeurjc.students.trainfyre.images;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.images.application.port.UploadUserAvatarUseCase;
import es.codeurjc.students.trainfyre.images.application.port.in.command.AvatarOwnerNotFoundException;
import es.codeurjc.students.trainfyre.images.application.port.in.command.Upload;
import es.codeurjc.students.trainfyre.images.application.port.out.ImagePort;
import es.codeurjc.students.trainfyre.images.domain.Image;
import es.codeurjc.students.trainfyre.images.infrastructure.adapter.in.scheduling.AvatarDeletionRetryScheduler;
import es.codeurjc.students.trainfyre.security.domain.AuthenticatedUser;
import es.codeurjc.students.trainfyre.security.domain.Role;
import es.codeurjc.students.trainfyre.users.application.port.in.DeleteUserUseCase;
import es.codeurjc.students.trainfyre.users.application.port.in.PurgeUnconfirmedUsersUseCase;
import es.codeurjc.students.trainfyre.users.application.port.in.command.DeleteUserCommand;
import es.codeurjc.students.trainfyre.users.application.port.out.UserDeletionPublisherPort;
import es.codeurjc.students.trainfyre.users.application.port.out.UserPort;
import es.codeurjc.students.trainfyre.users.domain.LinkToken;
import es.codeurjc.students.trainfyre.users.domain.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.io.ByteArrayInputStream;
import java.time.Duration;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/**
 * The avatar of an account goes away with it, with the real application context: the users module deletes the account
 * and the images module, told by an event, the picture.
 */
@SpringBootTest
class DeletedAccountAvatarIntegrationTest {

    private static final long TIMEOUT_MILLIS = Duration.ofSeconds(15).toMillis();
    private static final String PASSWORD = "a-long-password";

    @Autowired
    private PasswordEncoder passwordEncoder;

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

    @Autowired
    private UploadUserAvatarUseCase uploadAvatar;

    @MockitoBean
    private ImagePort imagePort;

    @MockitoSpyBean
    private UserDeletionPublisherPort deletionPublisher;

    @Test
    void shouldDeleteTheAvatarOfAnAccountThatItsOwnerDeletes() {
        UUID id = givenAnAccountRegisteredAt(Instant.now());

        deleteUser.execute(new DeleteUserCommand(new AuthenticatedUser(id, Set.of(Role.USER)), id, PASSWORD));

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
        deleteUser.execute(new DeleteUserCommand(new AuthenticatedUser(id, Set.of(Role.USER)), id, PASSWORD));
        verify(imagePort, timeout(TIMEOUT_MILLIS)).delete(id);
        assertThat(pendingEventsAbout(id)).isEqualTo(1);

        await().atMost(Duration.ofMillis(TIMEOUT_MILLIS)).untilAsserted(() -> {
            retryScheduler.retry();
            assertThat(pendingEventsAbout(id)).isZero();
        });

        verify(imagePort, atLeast(2)).delete(id);
    }

    @Test
    void shouldNotKeepTheAvatarThatArrivesWithTheSessionOfADeletedAccount() {
        UUID id = givenAnAccountRegisteredAt(Instant.now());
        AuthenticatedUser owner = new AuthenticatedUser(id, Set.of(Role.USER));
        Upload upload = new Upload(owner, new Image(id, new ByteArrayInputStream(new byte[]{1}), 1, "image/png"));
        uploadAvatar.execute(upload);
        verify(imagePort, never()).delete(id);
        deleteUser.execute(new DeleteUserCommand(owner, id, PASSWORD));
        verify(imagePort, timeout(TIMEOUT_MILLIS)).delete(id);

        assertThatThrownBy(() -> uploadAvatar.execute(upload)).isInstanceOf(AvatarOwnerNotFoundException.class);

        verify(imagePort, times(2)).delete(id);
    }

    @Test
    void shouldKeepTheAccountWhenItsDeletionCannotBeTold() {
        Instant now = Instant.now();
        UUID deletedByItsOwner = givenAnAccountRegisteredAt(now);
        UUID notConfirmed = givenAnAccountRegisteredAt(now.minus(Duration.ofHours(25)));
        DeleteUserCommand deletion = new DeleteUserCommand(
                new AuthenticatedUser(deletedByItsOwner, Set.of(Role.USER)), deletedByItsOwner, PASSWORD);
        doThrow(new IllegalStateException("the registry of events is down")).when(deletionPublisher).publish(any());

        assertThatThrownBy(() -> deleteUser.execute(deletion)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> purgeUnconfirmedUsers.execute(now)).isInstanceOf(IllegalStateException.class);

        assertThat(userPort.existsById(deletedByItsOwner)).isTrue();
        assertThat(userPort.existsById(notConfirmed)).isTrue();
    }

    private int pendingEventsAbout(UUID id) {
        return jdbcTemplate.queryForObject(
                "select count(*) from event_publication where serialized_event like ?", Integer.class, "%" + id + "%");
    }

    private UUID givenAnAccountRegisteredAt(Instant instant) {
        User user = User.register(new EmailAddress("avatar-" + UUID.randomUUID() + "@trainfyre.test"),
                passwordEncoder.encode(PASSWORD), LinkToken.hashOf(UUID.randomUUID().toString()), instant);
        userPort.save(user);
        return user.getId();
    }
}
