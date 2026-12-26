package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web;

import es.codeurjc.students.trainfyre.users.domain.EmailAlreadyRegisteredException;
import es.codeurjc.students.trainfyre.users.domain.InvalidCredentialsException;
import es.codeurjc.students.trainfyre.users.domain.InvalidEmailConfirmationException;
import es.codeurjc.students.trainfyre.users.domain.InvalidPasswordRecoveryException;
import es.codeurjc.students.trainfyre.users.domain.SessionNotRenewableException;
import es.codeurjc.students.trainfyre.users.domain.UserAccessDeniedException;
import es.codeurjc.students.trainfyre.users.domain.WrongCurrentPasswordException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Locale;
import java.util.NoSuchElementException;

@Slf4j
@RestControllerAdvice(assignableTypes = {UserController.class, AuthController.class})
public class UserExceptionHandler {

    /** The unique constraint of the email in the users table. */
    private static final String EMAIL_CONSTRAINT = "uk_users_email";

    @ExceptionHandler(InvalidCredentialsException.class)
    public ProblemDetail handleInvalidCredentials() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, "Invalid credentials");
    }

    @ExceptionHandler(SessionNotRenewableException.class)
    public ProblemDetail handleSessionNotRenewable() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, "The session can no longer be renewed");
    }

    /** Not 401: the session is still good, and a client that gets one signs out. */
    @ExceptionHandler(WrongCurrentPasswordException.class)
    public ProblemDetail handleWrongCurrentPassword() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, "The current password is not correct");
    }

    @ExceptionHandler(UserAccessDeniedException.class)
    public ProblemDetail handleAccessDenied(UserAccessDeniedException exception) {
        log.warn("Access denied: {}", exception.getMessage());
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, "Access denied");
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ProblemDetail handleNotFound() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Resource not found");
    }

    @ExceptionHandler(EmailAlreadyRegisteredException.class)
    public ProblemDetail handleEmailAlreadyRegistered() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Email already registered");
    }

    /**
     * Two requests that race for the same address are stopped by the unique constraint of the email: that is a
     * conflict. Any other broken constraint is a fault of the server, not of the request.
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleDataIntegrityViolation(DataIntegrityViolationException exception) {
        String cause = exception.getMostSpecificCause().getMessage();
        if (cause != null && cause.toLowerCase(Locale.ROOT).contains(EMAIL_CONSTRAINT)) return handleEmailAlreadyRegistered();

        log.error("Unexpected data integrity violation", exception);
        return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected error");
    }

    @ExceptionHandler(InvalidEmailConfirmationException.class)
    public ProblemDetail handleInvalidEmailConfirmation() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "The confirmation link is not valid or has expired");
    }

    @ExceptionHandler(InvalidPasswordRecoveryException.class)
    public ProblemDetail handleInvalidPasswordRecovery() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "The recovery link is not valid or has expired");
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail handleInvalidValue(IllegalArgumentException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
    }
}
