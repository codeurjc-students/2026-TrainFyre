package es.codeurjc.students.trainfyre.users.application.service;

import es.codeurjc.students.trainfyre.users.application.port.in.ConfirmEmailUseCase;
import es.codeurjc.students.trainfyre.users.application.port.in.command.ConfirmEmailCommand;
import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.users.application.port.out.UserPort;
import es.codeurjc.students.trainfyre.users.domain.EmailAlreadyRegisteredException;
import es.codeurjc.students.trainfyre.users.domain.EmailConfirmation;
import es.codeurjc.students.trainfyre.users.domain.InvalidEmailConfirmationException;
import es.codeurjc.students.trainfyre.users.domain.User;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

import java.time.Clock;

@Service
@AllArgsConstructor
public class ConfirmEmailService implements ConfirmEmailUseCase {

    private final UserPort userPort;
    private final Clock clock;

    @CommandHandler
    @Override
    public Void execute(ConfirmEmailCommand input) {
        String tokenHash = EmailConfirmation.hashOf(input.token());
        User user = userPort.findByPendingTokenHash(tokenHash).orElseThrow(InvalidEmailConfirmationException::new);

        // Another account may have taken the new address since the change was asked for.
        EmailAddress waiting = user.getVerification().pending().email();
        if (!waiting.equals(user.getEmail()) && userPort.existsByEmail(waiting)) {
            throw new EmailAlreadyRegisteredException();
        }

        user.confirmEmail(tokenHash, clock.instant());
        userPort.save(user);
        return null;
    }
}
