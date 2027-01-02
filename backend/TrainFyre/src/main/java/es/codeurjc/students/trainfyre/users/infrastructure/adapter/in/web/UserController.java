package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web;

import es.codeurjc.students.trainfyre.security.domain.AuthenticatedUser;
import es.codeurjc.students.trainfyre.security.domain.ClientAddress;
import es.codeurjc.students.trainfyre.users.application.port.in.ConfirmEmailUseCase;
import es.codeurjc.students.trainfyre.users.application.port.in.CreateUserUseCase;
import es.codeurjc.students.trainfyre.users.application.port.in.DeleteUserUseCase;
import es.codeurjc.students.trainfyre.users.application.port.in.GetUserByIdUseCase;
import es.codeurjc.students.trainfyre.users.application.port.in.ResendEmailConfirmationUseCase;
import es.codeurjc.students.trainfyre.users.application.port.in.UpdateUserUseCase;
import es.codeurjc.students.trainfyre.users.application.port.in.command.ResendEmailConfirmationCommand;
import es.codeurjc.students.trainfyre.users.application.port.in.query.GetUserByIdQuery;
import es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request.ConfirmEmailRequest;
import es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request.CreateUserRequest;
import es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request.DeleteUserRequest;
import es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request.UpdateUserRequest;
import es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.response.UserCreatedResponse;
import es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.response.UserResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

@AllArgsConstructor
@PrimaryAdapter
@RestController
@RequestMapping("/api/v2/users")
public class UserController {

    private final CreateUserUseCase createUserUseCase;
    private final GetUserByIdUseCase getUserByIdUseCase;
    private final UpdateUserUseCase updateUserUseCase;
    private final DeleteUserUseCase deleteUserUseCase;
    private final ConfirmEmailUseCase confirmEmailUseCase;
    private final ResendEmailConfirmationUseCase resendEmailConfirmationUseCase;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<UserCreatedResponse> createUser(@Valid @RequestBody CreateUserRequest request,
                                                          HttpServletRequest connection) {
        UUID id = createUserUseCase.execute(request.toCommand(ClientAddress.of(connection.getRemoteAddr())));

        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri().path("/{id}").build(id);
        return ResponseEntity.created(location).body(new UserCreatedResponse(id));
    }

    @GetMapping("/{id}")
    public UserResponse getUserById(@PathVariable("id") UUID id, @AuthenticationPrincipal AuthenticatedUser requester) {
        GetUserByIdQuery getUserByIdQuery = new GetUserByIdQuery(requester, id);
        return UserResponse.from(getUserByIdUseCase.execute(getUserByIdQuery));
    }

    @GetMapping("/me")
    public UserResponse getUserById(@AuthenticationPrincipal AuthenticatedUser requester) {
        GetUserByIdQuery getUserByIdQuery = new GetUserByIdQuery(requester, requester.id());
        return UserResponse.from(getUserByIdUseCase.execute(getUserByIdQuery));
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Void updateUser(
            @PathVariable("id") UUID id,
            @Valid @RequestBody UpdateUserRequest request,
            @AuthenticationPrincipal AuthenticatedUser requester,
            HttpServletRequest connection
    ) {
        return updateUserUseCase.execute(request.toCommand(requester, id, ClientAddress.of(connection.getRemoteAddr())));
    }

    @PutMapping("/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Void updateUser(
            @Valid @RequestBody UpdateUserRequest request,
            @AuthenticationPrincipal AuthenticatedUser requester,
            HttpServletRequest connection
    ) {
        return updateUserUseCase.execute(request.toCommand(requester, requester.id(), ClientAddress.of(connection.getRemoteAddr())));
    }

    /** Confirms the address waiting with the token of a confirmation link; it does not need a session. */
    @PostMapping("/email-confirmation")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Void confirmEmail(@Valid @RequestBody ConfirmEmailRequest request) {
        return confirmEmailUseCase.execute(request.toCommand());
    }

    /** Sends the confirmation link of the address waiting again. */
    @PostMapping("/{id}/confirmation-email")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public Void resendConfirmationEmail(@PathVariable("id") UUID id,
                                        @AuthenticationPrincipal AuthenticatedUser requester,
                                        HttpServletRequest connection) {
        return resendEmailConfirmationUseCase.execute(
                new ResendEmailConfirmationCommand(requester, id, ClientAddress.of(connection.getRemoteAddr())));
    }

    @PostMapping("/me/confirmation-email")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public Void resendConfirmationEmail(@AuthenticationPrincipal AuthenticatedUser requester,
                                        HttpServletRequest connection) {
        return resendEmailConfirmationUseCase.execute(
                new ResendEmailConfirmationCommand(requester, requester.id(), ClientAddress.of(connection.getRemoteAddr())));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Void deleteUser(@PathVariable("id") UUID id, @Valid @RequestBody DeleteUserRequest request,
                           @AuthenticationPrincipal AuthenticatedUser requester) {
        return deleteUserUseCase.execute(request.toCommand(requester, id));
    }
}
