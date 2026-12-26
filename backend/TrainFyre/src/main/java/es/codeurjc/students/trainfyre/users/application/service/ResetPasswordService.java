package es.codeurjc.students.trainfyre.users.application.service;

import es.codeurjc.students.trainfyre.users.application.port.in.ResetPasswordUseCase;
import es.codeurjc.students.trainfyre.users.application.port.in.command.ResetPasswordCommand;
import es.codeurjc.students.trainfyre.users.application.port.out.UserPort;
import es.codeurjc.students.trainfyre.users.domain.InvalidPasswordRecoveryException;
import es.codeurjc.students.trainfyre.users.domain.LinkToken;
import es.codeurjc.students.trainfyre.users.domain.User;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Clock;

@Service
@AllArgsConstructor
public class ResetPasswordService implements ResetPasswordUseCase {

    private final UserPort userPort;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    @CommandHandler
    @Override
    public Void execute(ResetPasswordCommand input) {
        String tokenHash = LinkToken.hashOf(input.token());
        User user = userPort.findByRecoveryTokenHash(tokenHash).orElseThrow(InvalidPasswordRecoveryException::new);

        user.recoverPassword(tokenHash, passwordEncoder.encode(input.password()), clock.instant());
        userPort.save(user);
        return null;
    }
}
