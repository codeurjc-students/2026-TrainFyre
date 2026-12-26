package es.codeurjc.students.trainfyre.security.domain;

import lombok.Getter;

import java.time.Duration;

/** Something was tried too many times, and can be tried again after {@code retryAfter}. */
@Getter
public class TooManyAttemptsException extends RuntimeException {

    private final Duration retryAfter;

    public TooManyAttemptsException(Duration retryAfter) {
        super("Too many attempts, try again in " + retryAfter);
        this.retryAfter = retryAfter;
    }
}
