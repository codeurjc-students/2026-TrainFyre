package es.codeurjc.students.trainfyre.users.application.service;

import es.codeurjc.students.trainfyre.users.application.port.in.PurgeUnconfirmedUsersUseCase;
import es.codeurjc.students.trainfyre.users.application.port.out.UserDeletionPublisherPort;
import es.codeurjc.students.trainfyre.users.application.port.out.UserPort;
import es.codeurjc.students.trainfyre.users.domain.EmailVerification;
import es.codeurjc.students.trainfyre.users.domain.event.UserDeleted;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@AllArgsConstructor
public class PurgeUnconfirmedUsersService implements PurgeUnconfirmedUsersUseCase {

    private final UserPort userPort;
    private final UserDeletionPublisherPort deletionPublisher;

    /** In one transaction, so an account is never deleted without the event that deletes what other modules keep of it. */
    @CommandHandler
    @Override
    @Transactional
    public Integer execute(Instant now) {
        List<UUID> deleted = userPort.deleteUnconfirmedRegisteredUpTo(now.minus(EmailVerification.CONFIRMATION_PERIOD));
        deleted.forEach(id -> deletionPublisher.publish(new UserDeleted(id)));

        return deleted.size();
    }
}
