package es.codeurjc.students.trainfyre.images.application.service;

import es.codeurjc.students.trainfyre.images.application.port.ForgetUserAvatarUseCase;
import es.codeurjc.students.trainfyre.images.application.port.out.ImagePort;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@AllArgsConstructor
public class ForgetUserAvatarService implements ForgetUserAvatarUseCase {

    private final ImagePort imagePort;

    @CommandHandler
    @Override
    public Void execute(UUID userId) {
        imagePort.delete(userId);

        return null;
    }
}
