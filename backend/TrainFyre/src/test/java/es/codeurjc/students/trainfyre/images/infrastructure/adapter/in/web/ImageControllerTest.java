package es.codeurjc.students.trainfyre.images.infrastructure.adapter.in.web;

import es.codeurjc.students.trainfyre.images.application.port.DeleteUserAvatarUseCase;
import es.codeurjc.students.trainfyre.images.application.port.FindUserAvatarUseCase;
import es.codeurjc.students.trainfyre.images.application.port.UploadUserAvatarUseCase;
import es.codeurjc.students.trainfyre.security.domain.AuthenticatedUser;
import es.codeurjc.students.trainfyre.security.domain.Role;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ImageControllerTest {

    private static final UUID USER_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final AuthenticatedUser USER = new AuthenticatedUser(USER_ID, Set.of(Role.USER));

    @Mock
    private UploadUserAvatarUseCase uploadUserAvatarUseCase;
    @Mock
    private FindUserAvatarUseCase findUserAvatarUseCase;
    @Mock
    private DeleteUserAvatarUseCase deleteUserAvatarUseCase;
    @Mock
    private MultipartFile file;

    private ImageController controller() {
        return new ImageController(uploadUserAvatarUseCase, findUserAvatarUseCase, deleteUserAvatarUseCase);
    }

    @Test
    void shouldThrowUncheckedIOExceptionWhenTheFileCannotBeRead() throws IOException {
        IOException failure = new IOException("disk failure");
        when(file.isEmpty()).thenReturn(false);
        when(file.getInputStream()).thenThrow(failure);

        assertThatThrownBy(() -> controller().upload(USER_ID, USER, file))
                .isInstanceOf(UncheckedIOException.class)
                .hasCause(failure);

        verifyNoInteractions(uploadUserAvatarUseCase);
    }

    @Test
    void shouldThrowUncheckedIOExceptionWhenTheOwnFileCannotBeRead() throws IOException {
        IOException failure = new IOException("disk failure");
        when(file.isEmpty()).thenReturn(false);
        when(file.getInputStream()).thenThrow(failure);

        assertThatThrownBy(() -> controller().upload(USER, file))
                .isInstanceOf(UncheckedIOException.class)
                .hasCause(failure);

        verifyNoInteractions(uploadUserAvatarUseCase);
    }
}
