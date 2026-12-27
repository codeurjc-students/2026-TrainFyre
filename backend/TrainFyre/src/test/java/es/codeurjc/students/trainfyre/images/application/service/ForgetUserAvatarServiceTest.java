package es.codeurjc.students.trainfyre.images.application.service;

import es.codeurjc.students.trainfyre.images.application.port.out.ImagePort;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class ForgetUserAvatarServiceTest {

    private final ImagePort imagePort = mock(ImagePort.class);
    private final ForgetUserAvatarService service = new ForgetUserAvatarService(imagePort);

    @Test
    void shouldDeleteTheAvatarOfTheAccount() {
        UUID userId = UUID.randomUUID();

        service.execute(userId);

        verify(imagePort).delete(userId);
    }
}
