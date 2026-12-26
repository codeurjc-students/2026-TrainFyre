package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web;

import es.codeurjc.students.trainfyre.security.domain.AuthenticatedUser;
import es.codeurjc.students.trainfyre.security.domain.ClientAddress;
import es.codeurjc.students.trainfyre.users.application.port.in.LoginUseCase;
import es.codeurjc.students.trainfyre.users.application.port.in.RenewSessionUseCase;
import es.codeurjc.students.trainfyre.users.application.port.in.RequestPasswordRecoveryUseCase;
import es.codeurjc.students.trainfyre.users.application.port.in.ResetPasswordUseCase;
import es.codeurjc.students.trainfyre.users.application.port.in.command.RenewSessionCommand;
import es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request.LoginRequest;
import es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request.RequestPasswordRecoveryRequest;
import es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request.ResetPasswordRequest;
import es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.response.TokenResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.annotation.CurrentSecurityContext;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@PrimaryAdapter
@RestController
@RequestMapping("/api/v2/auth")
@RequiredArgsConstructor
public class AuthController {

    private final LoginUseCase loginUseCase;
    private final RenewSessionUseCase renewSessionUseCase;
    private final RequestPasswordRecoveryUseCase requestPasswordRecoveryUseCase;
    private final ResetPasswordUseCase resetPasswordUseCase;

    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest connection) {
        return TokenResponse.from(loginUseCase.execute(request.toCommand(ClientAddress.of(connection.getRemoteAddr()))));
    }

    /** A new token for a session whose token has not expired yet, so whoever is using the application stays signed in. */
    @PostMapping("/refresh")
    public TokenResponse refresh(@AuthenticationPrincipal AuthenticatedUser requester,
                                 @CurrentSecurityContext(expression = "authentication.signedInAt") Instant signedInAt) {
        return TokenResponse.from(renewSessionUseCase.execute(new RenewSessionCommand(requester, signedInAt)));
    }

    /** Sends a link to choose another password. The answer is the same when no account has the address. */
    @PostMapping("/password-recovery")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public Void requestPasswordRecovery(@Valid @RequestBody RequestPasswordRecoveryRequest request,
                                        HttpServletRequest connection) {
        return requestPasswordRecoveryUseCase.execute(request.toCommand(ClientAddress.of(connection.getRemoteAddr())));
    }

    /** Changes a forgotten password with the token of the link; it does not need a session. */
    @PostMapping("/password-reset")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Void resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        return resetPasswordUseCase.execute(request.toCommand());
    }
}
