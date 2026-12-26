package es.codeurjc.students.trainfyre.security.infrastructure.adapter.in.web;

import es.codeurjc.students.trainfyre.security.domain.TooManyAttemptsException;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** What the security of the application rejects in the operations of any module. */
@RestControllerAdvice
public class SecurityExceptionHandler {

    /** The standard header Retry-After says in how many seconds it can be tried again. */
    @ExceptionHandler(TooManyAttemptsException.class)
    public ResponseEntity<ProblemDetail> handleTooManyAttempts(TooManyAttemptsException exception) {
        throw new UnsupportedOperationException();
    }
}
