package es.codeurjc.students.trainfyre.images.infrastructure.adapter.in.event;

import es.codeurjc.students.trainfyre.images.application.port.ForgetUserAvatarUseCase;
import es.codeurjc.students.trainfyre.users.domain.event.UserDeleted;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/**
 * Deletes the avatar of each account deleted in the users module, after that module commits.
 */
@Component
@PrimaryAdapter
@AllArgsConstructor
public class UserDeletedListener {

    private final ForgetUserAvatarUseCase forgetAvatar;

    @ApplicationModuleListener
    public void onUserDeleted(UserDeleted event) {
        forgetAvatar.execute(event.userId());
    }
}
