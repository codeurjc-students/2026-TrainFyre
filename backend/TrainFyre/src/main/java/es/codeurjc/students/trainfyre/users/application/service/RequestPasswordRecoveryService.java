package es.codeurjc.students.trainfyre.users.application.service;

import es.codeurjc.students.trainfyre.users.application.port.in.RequestPasswordRecoveryUseCase;
import es.codeurjc.students.trainfyre.users.application.port.in.command.RequestPasswordRecoveryCommand;
import es.codeurjc.students.trainfyre.users.application.port.out.AccountMailPort;
import es.codeurjc.students.trainfyre.users.application.port.out.LinkTokenPort;
import es.codeurjc.students.trainfyre.users.application.port.out.UserPort;
import es.codeurjc.students.trainfyre.users.domain.LinkToken;
import es.codeurjc.students.trainfyre.users.domain.User;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

import java.time.Clock;

@Service
@AllArgsConstructor
public class RequestPasswordRecoveryService implements RequestPasswordRecoveryUseCase {

    private final UserPort userPort;
    private final LinkTokenPort tokenPort;
    private final AccountMailPort mailPort;
    private final AccountAttemptLimits limits;
    private final Clock clock;

    @CommandHandler
    @Override
    public Void execute(RequestPasswordRecoveryCommand input) {
        limits.countEmailRequest(input.client());
        limits.countRecoveryOf(input.email());

        // Whether the address has an account is never told: anyone can ask.
        userPort.findByEmail(input.email()).ifPresent(this::sendLinkTo);
        return null;
    }

    private void sendLinkTo(User user) {
        limits.countAccountEmail();
        String token = tokenPort.newToken();
        user.requestPasswordRecovery(LinkToken.hashOf(token), clock.instant());

        userPort.save(user);
        mailPort.sendPasswordRecovery(user.getEmail(), token);
    }
}
