package es.codeurjc.students.trainfyre.users.application.service;

import es.codeurjc.students.trainfyre.users.application.port.in.PurgeUnconfirmedUsersUseCase;
import es.codeurjc.students.trainfyre.users.application.port.out.UserPort;
import es.codeurjc.students.trainfyre.users.domain.EmailVerification;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
@AllArgsConstructor
public class PurgeUnconfirmedUsersService implements PurgeUnconfirmedUsersUseCase {

    private final UserPort userPort;

    @CommandHandler
    @Override
    public Integer execute(Instant now) {
        return userPort.deleteUnconfirmedRegisteredUpTo(now.minus(EmailVerification.CONFIRMATION_PERIOD));
    }
}
