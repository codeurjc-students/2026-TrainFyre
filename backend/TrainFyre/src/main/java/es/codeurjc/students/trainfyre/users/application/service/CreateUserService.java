package es.codeurjc.students.trainfyre.users.application.service;

import es.codeurjc.students.trainfyre.users.application.port.in.CreateUserUseCase;
import es.codeurjc.students.trainfyre.users.application.port.in.command.CreateUserCommand;
import es.codeurjc.students.trainfyre.users.application.port.out.AccountMailPort;
import es.codeurjc.students.trainfyre.users.application.port.out.LinkTokenPort;
import es.codeurjc.students.trainfyre.users.application.port.out.UserPort;
import es.codeurjc.students.trainfyre.users.application.port.out.AccountMailPort.ConfirmationPurpose;
import es.codeurjc.students.trainfyre.users.domain.EmailAlreadyRegisteredException;
import es.codeurjc.students.trainfyre.users.domain.LinkToken;
import es.codeurjc.students.trainfyre.users.domain.User;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.UUID;

@Service
@AllArgsConstructor
public class CreateUserService implements CreateUserUseCase {

    private final UserPort userPort;
    private final PasswordEncoder passwordEncoder;
    private final LinkTokenPort tokenPort;
    private final AccountMailPort mailPort;
    private final AccountAttemptLimits limits;
    private final Clock clock;

    @CommandHandler
    @Override
    public UUID execute(CreateUserCommand input) {
        limits.countEmailRequest(input.client());
        if (userPort.existsByEmail(input.email())) throw new EmailAlreadyRegisteredException();
        limits.countConfirmationTo(input.email());

        String passwordHash = passwordEncoder.encode(input.password());
        String token = tokenPort.newToken();

        User user = User.register(input.email(), passwordHash, LinkToken.hashOf(token), clock.instant());
        userPort.save(user);
        mailPort.sendEmailConfirmation(user.getEmail(), token, ConfirmationPurpose.NEW_ACCOUNT);

        return user.getId();
    }
}
