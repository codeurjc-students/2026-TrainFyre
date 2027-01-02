package es.codeurjc.students.trainfyre.users.application.service;

import es.codeurjc.students.trainfyre.security.domain.AccessToken;
import es.codeurjc.students.trainfyre.security.domain.AccessTokenIssuer;
import es.codeurjc.students.trainfyre.security.domain.AuthenticatedUser;
import es.codeurjc.students.trainfyre.users.application.port.in.LoginUseCase;
import es.codeurjc.students.trainfyre.users.application.port.in.command.LoginCommand;
import es.codeurjc.students.trainfyre.users.application.port.out.UserPort;
import es.codeurjc.students.trainfyre.users.domain.InvalidCredentialsException;
import es.codeurjc.students.trainfyre.users.domain.User;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.Optional;
import java.util.UUID;

@Service
public class LoginService implements LoginUseCase {

    private final UserPort userPort;
    private final PasswordEncoder passwordEncoder;
    private final AccessTokenIssuer accessTokenIssuer;
    private final AccountAttemptLimits limits;
    private final Clock clock;
    private final String unknownUserPasswordHash;

    public LoginService(UserPort userPort, PasswordEncoder passwordEncoder, AccessTokenIssuer accessTokenIssuer,
                        AccountAttemptLimits limits, Clock clock) {
        this.userPort = userPort;
        this.passwordEncoder = passwordEncoder;
        this.accessTokenIssuer = accessTokenIssuer;
        this.limits = limits;
        this.clock = clock;
        this.unknownUserPasswordHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    @CommandHandler
    @Override
    public AccessToken execute(LoginCommand input) {
        limits.assertCanSignIn(input.email(), input.client());
        limits.countSignIn(input.email(), input.client());

        Optional<User> candidate = userPort.findByEmail(input.email());

        String storedHash = candidate.map(user -> user.getPassword().hash()).orElse(unknownUserPasswordHash);
        boolean passwordMatches = passwordEncoder.matches(input.password(), storedHash);

        if (candidate.isEmpty() || !passwordMatches) {
            limits.countFailedSignIn(input.email(), input.client());
            throw new InvalidCredentialsException();
        }

        User user = candidate.get();

        return accessTokenIssuer.issue(new AuthenticatedUser(user.getId(), user.getRoles()), clock.instant());
    }
}
