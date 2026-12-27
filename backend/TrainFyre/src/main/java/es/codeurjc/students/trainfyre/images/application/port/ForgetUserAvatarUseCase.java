package es.codeurjc.students.trainfyre.images.application.port;

import es.codeurjc.students.trainfyre.common.UseCase;

import java.util.UUID;

/**
 * Deletes the avatar, if any, of an account that no longer exists. Nobody asks for it, so there is no one to authorize.
 */
public interface ForgetUserAvatarUseCase extends UseCase<UUID, Void> {
}
