package es.codeurjc.students.trainfyre.images.infrastructure.adapter.in.event;

import es.codeurjc.students.trainfyre.images.application.port.ForgetUserAvatarUseCase;
import es.codeurjc.students.trainfyre.users.domain.event.UserDeleted;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class UserDeletedListenerTest {

    private final ForgetUserAvatarUseCase forgetAvatar = mock(ForgetUserAvatarUseCase.class);
    private final UserDeletedListener listener = new UserDeletedListener(forgetAvatar);

    @Test
    void shouldForgetTheAvatarOfTheDeletedAccount() {
        UUID userId = UUID.randomUUID();

        listener.onUserDeleted(new UserDeleted(userId));

        verify(forgetAvatar).execute(userId);
    }
}
