package es.codeurjc.students.trainfyre.users.application.service;

import es.codeurjc.students.trainfyre.users.application.port.in.ResendEmailConfirmationUseCase;
import es.codeurjc.students.trainfyre.users.application.port.in.command.ResendEmailConfirmationCommand;
import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.users.application.port.out.AccountMailPort;
import es.codeurjc.students.trainfyre.users.application.port.out.AccountMailPort.ConfirmationPurpose;
import es.codeurjc.students.trainfyre.users.application.port.out.ConfirmationTokenPort;
import es.codeurjc.students.trainfyre.users.application.port.out.UserPort;
import es.codeurjc.students.trainfyre.users.domain.EmailConfirmation;
import es.codeurjc.students.trainfyre.users.domain.User;
import es.codeurjc.students.trainfyre.users.domain.UserAccessPolicy;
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
        UserAccessPolicy.assertCanManage(input.requester(), input.id());

        User user = userPort.findById(input.id(), User.class);
        String token = tokenPort.newToken();
        EmailAddress to = user.renewEmailConfirmation(EmailConfirmation.hashOf(token), clock.instant());

        userPort.save(user);
        mailPort.sendEmailConfirmation(to, token, ConfirmationPurpose.forAccount(user.getVerification().confirmed()));
        return null;
    }
}
