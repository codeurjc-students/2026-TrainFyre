package es.codeurjc.students.trainfyre.images.application.service;

import es.codeurjc.students.trainfyre.images.application.port.UploadUserAvatarUseCase;
import es.codeurjc.students.trainfyre.images.application.port.in.command.AvatarOwnerNotFoundException;
import es.codeurjc.students.trainfyre.images.application.port.in.command.Upload;
import es.codeurjc.students.trainfyre.images.application.port.out.AccountPort;
import es.codeurjc.students.trainfyre.images.application.port.out.ImagePort;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Keeps the picture of an account. The account is looked for after saving, not before: if it is deleted in the middle,
 * either this service sees that it is missing or the event of its deletion arrives later and takes the picture away.
 */
@Service
@AllArgsConstructor
public class UploadUserAvatarService implements UploadUserAvatarUseCase {

    private final ImagePort imagePort;
    private final AccountPort accountPort;

    @CommandHandler
    @Override
    public Void execute(Upload input) {

        input.assertCanChangeAvatar();

        imagePort.save(input.image());

        UUID accountId = input.image().uuid();
        if (!accountPort.exists(accountId)) {
            imagePort.delete(accountId);
            throw new AvatarOwnerNotFoundException(accountId);
        }

        return null;
    }
}
