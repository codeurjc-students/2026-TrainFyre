package es.codeurjc.students.trainfyre.users.application.service;

import es.codeurjc.students.trainfyre.security.domain.AccessToken;
import es.codeurjc.students.trainfyre.security.domain.AccessTokenIssuer;
import es.codeurjc.students.trainfyre.users.application.port.in.RenewSessionUseCase;
import es.codeurjc.students.trainfyre.users.application.port.in.command.RenewSessionCommand;
import es.codeurjc.students.trainfyre.users.application.port.out.UserPort;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

import java.time.Clock;

@Service
@AllArgsConstructor
public class RenewSessionService implements RenewSessionUseCase {

    private final UserPort userPort;
    private final AccessTokenIssuer accessTokenIssuer;
    private final Clock clock;

    @CommandHandler
    @Override
    public AccessToken execute(RenewSessionCommand input) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
