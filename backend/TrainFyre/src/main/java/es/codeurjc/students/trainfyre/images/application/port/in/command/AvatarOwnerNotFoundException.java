package es.codeurjc.students.trainfyre.images.application.port.in.command;

import java.util.UUID;

public class AvatarOwnerNotFoundException extends RuntimeException {
    public AvatarOwnerNotFoundException(UUID accountId) {
        super("There is no account for the avatar: " + accountId);
    }
}
