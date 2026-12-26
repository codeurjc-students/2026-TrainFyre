package es.codeurjc.students.trainfyre.security.infrastructure.adapter.in.web;

import es.codeurjc.students.trainfyre.security.domain.PasswordChecksBusyException;
import es.codeurjc.students.trainfyre.security.domain.TooManyAttemptsException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** What the security of the application rejects in the operations of any module. */
@RestControllerAdvice
public class SecurityExceptionHandler {

    private static final String SECONDS_UNTIL_THE_QUEUE_MOVES = "5";

    /** The standard header Retry-After says in how many seconds it can be tried again. */
    @ExceptionHandler(TooManyAttemptsException.class)
    public ResponseEntity<ProblemDetail> handleTooManyAttempts(TooManyAttemptsException exception) {
        // Rounded up: trying again a moment too soon would be rejected.
        long seconds = exception.getRetryAfter().toSeconds() + 1;

        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header(HttpHeaders.RETRY_AFTER, Long.toString(seconds))
                .body(ProblemDetail.forStatusAndDetail(HttpStatus.TOO_MANY_REQUESTS, "Too many attempts"));
    }

    /** The server is well, but busy: the turn of the passwords that are waiting takes a few seconds. */
    @ExceptionHandler(PasswordChecksBusyException.class)
    public ResponseEntity<ProblemDetail> handlePasswordChecksBusy() {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .header(HttpHeaders.RETRY_AFTER, SECONDS_UNTIL_THE_QUEUE_MOVES)
                .body(ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, "Too many sign-ins at the same time"));
    }
}
