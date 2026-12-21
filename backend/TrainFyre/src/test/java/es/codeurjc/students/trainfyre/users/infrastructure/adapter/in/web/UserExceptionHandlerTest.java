package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web;

import es.codeurjc.students.trainfyre.users.domain.UserAccessDeniedException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class UserExceptionHandlerTest {

    private final UserExceptionHandler handler = new UserExceptionHandler();

    @Test
    void shouldAnswerUnauthorizedWithAGenericDetailWhenCredentialsAreInvalid() {
        ProblemDetail problem = handler.handleInvalidCredentials();

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED.value());
        assertThat(problem.getDetail()).isEqualTo("Invalid credentials");
    }

    @Test
    void shouldAnswerForbiddenWithoutLeakingTheIdsWhenAccessIsDenied() {
        ProblemDetail problem = handler.handleAccessDenied(
                new UserAccessDeniedException(UUID.randomUUID(), UUID.randomUUID()));

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.FORBIDDEN.value());
        assertThat(problem.getDetail()).isEqualTo("Access denied");
    }

    @Test
    void shouldAnswerNotFoundWithAGenericDetailWhenTheUserDoesNotExist() {
        ProblemDetail problem = handler.handleNotFound();

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.NOT_FOUND.value());
        assertThat(problem.getDetail()).isEqualTo("Resource not found");
    }

    @Test
    void shouldAnswerBadRequestWithTheReasonWhenAValueBreaksADomainRule() {
        ProblemDetail problem = handler.handleInvalidValue(
                new IllegalArgumentException("the window should end after it starts, on the same day"));

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(problem.getDetail()).isEqualTo("the window should end after it starts, on the same day");
    }

    @Test
    void shouldAnswerConflictWhenTheEmailBelongsToAnotherAccount() {
        ProblemDetail problem = handler.handleEmailAlreadyRegistered();

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.CONFLICT.value());
        assertThat(problem.getDetail()).isEqualTo("Email already registered");
    }

    @Test
    void shouldAnswerBadRequestWithoutTellingWhyWhenAConfirmationLinkIsNotValid() {
        ProblemDetail problem = handler.handleInvalidEmailConfirmation();

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(problem.getDetail()).isEqualTo("The confirmation link is not valid or has expired");
    }

}
