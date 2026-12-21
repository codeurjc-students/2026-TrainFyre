package es.codeurjc.students.trainfyre.users.application.service;

import es.codeurjc.students.trainfyre.users.application.port.in.ConfirmEmailUseCase;
import es.codeurjc.students.trainfyre.users.application.port.in.command.ConfirmEmailCommand;
import es.codeurjc.students.trainfyre.users.application.port.out.UserPort;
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
        throw new UnsupportedOperationException("not implemented yet");
    }
}
