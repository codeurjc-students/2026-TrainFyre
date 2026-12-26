package es.codeurjc.students.trainfyre.users.application.service;

import es.codeurjc.students.trainfyre.users.application.port.in.ResendEmailConfirmationUseCase;
import es.codeurjc.students.trainfyre.users.application.port.in.command.ResendEmailConfirmationCommand;
import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.users.application.port.out.AccountMailPort;
import es.codeurjc.students.trainfyre.users.application.port.out.AccountMailPort.ConfirmationPurpose;
import es.codeurjc.students.trainfyre.users.application.port.out.LinkTokenPort;
import es.codeurjc.students.trainfyre.users.application.port.out.UserPort;
import es.codeurjc.students.trainfyre.users.domain.LinkToken;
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
    private final LinkTokenPort tokenPort;
    private final AccountMailPort mailPort;
    private final AccountAttemptLimits limits;
    private final Clock clock;

    @CommandHandler
    @Override
    public Void execute(ResendEmailConfirmationCommand input) {
        UserAccessPolicy.assertCanManage(input.requester(), input.id());
        limits.countEmailRequest(input.client());

        User user = userPort.findById(input.id(), User.class);
        String token = tokenPort.newToken();
        EmailAddress to = user.renewEmailConfirmation(LinkToken.hashOf(token), clock.instant());
        limits.countConfirmationTo(to);

        userPort.save(user);
        mailPort.sendEmailConfirmation(to, token, ConfirmationPurpose.forAccount(user.getVerification().confirmed()));
        return null;
    }
}
