package es.codeurjc.students.trainfyre.users.application.service;

import es.codeurjc.students.trainfyre.users.application.port.in.UpdateUserUseCase;
import es.codeurjc.students.trainfyre.users.application.port.in.command.UpdateUserCommand;
import es.codeurjc.students.trainfyre.users.application.port.out.AccountMailPort;
import es.codeurjc.students.trainfyre.users.application.port.out.LinkTokenPort;
import es.codeurjc.students.trainfyre.users.application.port.out.UserPort;
import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.users.application.port.out.AccountMailPort.ConfirmationPurpose;
import es.codeurjc.students.trainfyre.users.domain.EmailAlreadyRegisteredException;
import es.codeurjc.students.trainfyre.users.domain.LinkToken;
import es.codeurjc.students.trainfyre.users.domain.User;
import es.codeurjc.students.trainfyre.users.domain.UserAccessPolicy;
import es.codeurjc.students.trainfyre.users.domain.WrongCurrentPasswordException;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Clock;

@Service
@AllArgsConstructor
public class UpdateUserService implements UpdateUserUseCase {

    private final UserPort userPort;

    private final PasswordEncoder passwordEncoder;
    private final LinkTokenPort tokenPort;
    private final AccountMailPort mailPort;
    private final AccountAttemptLimits limits;
    private final Clock clock;

    @CommandHandler
    @Override
    public Void execute(UpdateUserCommand input) {
        UserAccessPolicy.assertCanManage(input.requester(), input.id());

        User user = userPort.findById(input.id(), User.class);
        if (input.currentPassword() != null) assertCurrentPassword(user, input.currentPassword());

        // The password first: it forgets the address that waited, but not the one of this request.
        if (input.password() != null) {
            String passwordHash = passwordEncoder.encode(input.password());
            user.changePassword(passwordHash, clock.instant());
        }

        String token = input.email() == null ? null : requestEmailChange(user, input);

        // The deleted ones first: an account with all its alerts can change one of them for another.
        var subscriptionsToDelete = input.alertSubscriptionListToDelete();
        if (subscriptionsToDelete != null) {
            subscriptionsToDelete.forEach(user::deleteAlertSubscription);
        }

        var subscriptionsToAdd = input.alertSubscriptionListToAdd();
        if (subscriptionsToAdd != null) {
            subscriptionsToAdd.forEach(user::addAlertSubscription);
        }

        userPort.save(user);

        if (token != null) {
            mailPort.sendEmailConfirmation(user.getVerification().pending().email(), token,
                    ConfirmationPurpose.forAccount(user.getVerification().confirmed()));
        }
        return null;
    }

    private void assertCurrentPassword(User user, String currentPassword) {
        limits.assertCanCheckPassword(user.getId());
        if (passwordEncoder.matches(currentPassword, user.getPassword().hash())) return;

        limits.countWrongPassword(user.getId());
        throw new WrongCurrentPasswordException();
    }

    /** Asks to confirm the new address and returns the token of its link. */
    private String requestEmailChange(User user, UpdateUserCommand input) {
        EmailAddress newEmail = input.email();
        limits.countEmailRequest(input.client());
        if (!newEmail.equals(user.getEmail()) && userPort.existsByEmail(newEmail)) {
            throw new EmailAlreadyRegisteredException();
        }
        limits.countConfirmationTo(newEmail);

        String token = tokenPort.newToken();
        user.requestEmailChange(newEmail, LinkToken.hashOf(token), clock.instant());
        return token;
    }
}
