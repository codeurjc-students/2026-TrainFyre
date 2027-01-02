package es.codeurjc.students.trainfyre.users.application.service;

import es.codeurjc.students.trainfyre.users.application.port.in.DeleteUserUseCase;
import es.codeurjc.students.trainfyre.users.application.port.in.command.DeleteUserCommand;
import es.codeurjc.students.trainfyre.users.application.port.out.UserDeletionPublisherPort;
import es.codeurjc.students.trainfyre.users.application.port.out.UserPort;
import es.codeurjc.students.trainfyre.users.domain.User;
import es.codeurjc.students.trainfyre.users.domain.UserAccessPolicy;
import es.codeurjc.students.trainfyre.users.domain.event.UserDeleted;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


@Service
@AllArgsConstructor
public class DeleteUserService implements DeleteUserUseCase {

    private final UserPort userPort;
    private final CurrentPasswordCheck currentPasswordCheck;
    private final UserDeletionPublisherPort deletionPublisher;

    /** In one transaction, so an account is never deleted without the event that deletes what other modules keep of it. */
    @CommandHandler
    @Override
    @Transactional
    public Void execute(DeleteUserCommand input) {

        UserAccessPolicy.assertCanManage(input.requester(), input.id());

        currentPasswordCheck.assertIsOf(userPort.findById(input.id(), User.class), input.currentPassword());

        userPort.delete(input.id());
        deletionPublisher.publish(new UserDeleted(input.id()));

        return null;
    }
}
