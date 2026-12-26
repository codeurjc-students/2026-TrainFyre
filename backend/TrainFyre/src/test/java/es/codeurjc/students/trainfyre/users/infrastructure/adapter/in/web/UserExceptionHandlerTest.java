package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web;

import es.codeurjc.students.trainfyre.users.domain.UserAccessDeniedException;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

import java.sql.SQLException;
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
    void shouldAnswerUnauthorizedWhenTheSessionCannotBeRenewed() {
        ProblemDetail problem = handler.handleSessionNotRenewable();

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED.value());
        assertThat(problem.getDetail()).isEqualTo("The session can no longer be renewed");
    }

    /** Not 401: the session is still good, and a client that gets one signs out. */
    @Test
    void shouldAnswerForbiddenWhenTheCurrentPasswordIsNotCorrect() {
        ProblemDetail problem = handler.handleWrongCurrentPassword();

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.FORBIDDEN.value());
        assertThat(problem.getDetail()).isEqualTo("The current password is not correct");
    }

    @Test
    void shouldAnswerBadRequestWithoutTellingWhyWhenARecoveryLinkIsNotValid() {
        ProblemDetail problem = handler.handleInvalidPasswordRecovery();

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(problem.getDetail()).isEqualTo("The recovery link is not valid or has expired");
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
    void shouldAnswerConflictWhenTheDatabaseStopsASecondAccountWithTheSameEmail() {
        var violation = new DataIntegrityViolationException("insert failed",
                new SQLException("duplicate key value violates unique constraint \"uk_users_email\""));

        ProblemDetail problem = handler.handleDataIntegrityViolation(violation);

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.CONFLICT.value());
        assertThat(problem.getDetail()).isEqualTo("Email already registered");
    }

    @Test
    void shouldAnswerAServerErrorWhenAnotherConstraintIsBroken() {
        var violation = new DataIntegrityViolationException("insert failed",
                new SQLException("value too long for type character varying(255)"));

        ProblemDetail problem = handler.handleDataIntegrityViolation(violation);

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR.value());
        assertThat(problem.getDetail()).isEqualTo("Unexpected error");
    }

    @Test
    void shouldAnswerBadRequestWithoutTellingWhyWhenAConfirmationLinkIsNotValid() {
        ProblemDetail problem = handler.handleInvalidEmailConfirmation();

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(problem.getDetail()).isEqualTo("The confirmation link is not valid or has expired");
    }

}
