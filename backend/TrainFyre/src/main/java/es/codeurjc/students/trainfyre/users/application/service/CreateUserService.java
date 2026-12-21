package es.codeurjc.students.trainfyre.users.application.service;

import es.codeurjc.students.trainfyre.users.application.port.in.CreateUserUseCase;
import es.codeurjc.students.trainfyre.users.application.port.in.command.CreateUserCommand;
import es.codeurjc.students.trainfyre.users.application.port.out.AccountMailPort;
import es.codeurjc.students.trainfyre.users.application.port.out.ConfirmationTokenPort;
import es.codeurjc.students.trainfyre.users.application.port.out.UserPort;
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
    private final ConfirmationTokenPort tokenPort;
    private final AccountMailPort mailPort;
    private final Clock clock;

    @CommandHandler
    @Override
    public UUID execute(CreateUserCommand input) {

        String passwordHash = passwordEncoder.encode(input.password());

        User user = User.createUser(input.email(), passwordHash);

        userPort.save(user);

        return user.getId();

    }
}
