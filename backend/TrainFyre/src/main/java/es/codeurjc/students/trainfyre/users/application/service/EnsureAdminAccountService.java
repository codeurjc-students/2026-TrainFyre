package es.codeurjc.students.trainfyre.users.application.service;

import es.codeurjc.students.trainfyre.users.application.port.in.EnsureAdminAccountUseCase;
import es.codeurjc.students.trainfyre.users.application.port.in.command.EnsureAdminAccountCommand;
import es.codeurjc.students.trainfyre.users.application.port.out.UserPort;
import es.codeurjc.students.trainfyre.users.domain.User;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Clock;

@Service
@AllArgsConstructor
public class EnsureAdminAccountService implements EnsureAdminAccountUseCase {

    private final UserPort userPort;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    @CommandHandler
    @Override
    public Boolean execute(EnsureAdminAccountCommand input) {
        if (userPort.existsByEmail(input.email())) return false;

        userPort.save(User.createAdministrator(input.email(), passwordEncoder.encode(input.password()), clock.instant()));

        return true;
    }
}
