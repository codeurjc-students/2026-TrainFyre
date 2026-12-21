package es.codeurjc.students.trainfyre.users.application.service;

import es.codeurjc.students.trainfyre.users.application.port.in.ResendEmailConfirmationUseCase;
import es.codeurjc.students.trainfyre.users.application.port.in.command.ResendEmailConfirmationCommand;
import es.codeurjc.students.trainfyre.users.application.port.out.AccountMailPort;
import es.codeurjc.students.trainfyre.users.application.port.out.ConfirmationTokenPort;
import es.codeurjc.students.trainfyre.users.application.port.out.UserPort;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

import java.time.Clock;

@Service
@AllArgsConstructor
public class ResendEmailConfirmationService implements ResendEmailConfirmationUseCase {

    private final UserPort userPort;
    private final ConfirmationTokenPort tokenPort;
    private final AccountMailPort mailPort;
    private final Clock clock;

    @CommandHandler
    @Override
    public Void execute(ResendEmailConfirmationCommand input) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
