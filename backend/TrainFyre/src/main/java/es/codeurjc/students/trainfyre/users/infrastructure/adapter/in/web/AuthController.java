package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web;

import es.codeurjc.students.trainfyre.security.domain.AuthenticatedUser;
import es.codeurjc.students.trainfyre.users.application.port.in.LoginUseCase;
import es.codeurjc.students.trainfyre.users.application.port.in.RenewSessionUseCase;
import es.codeurjc.students.trainfyre.users.application.port.in.command.RenewSessionCommand;
import es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request.LoginRequest;
import es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.response.TokenResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.annotation.CurrentSecurityContext;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@PrimaryAdapter
@RestController
@RequestMapping("/api/v2/auth")
@RequiredArgsConstructor
public class AuthController {

    private final LoginUseCase loginUseCase;
    private final RenewSessionUseCase renewSessionUseCase;

    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        return TokenResponse.from(loginUseCase.execute(request.toCommand()));
    }

    /** A new token for a session whose token has not expired yet, so whoever is using the application stays signed in. */
    @PostMapping("/refresh")
    public TokenResponse refresh(@AuthenticationPrincipal AuthenticatedUser requester,
                                 @CurrentSecurityContext(expression = "authentication.signedInAt") Instant signedInAt) {
        return TokenResponse.from(renewSessionUseCase.execute(new RenewSessionCommand(requester, signedInAt)));
    }
}
