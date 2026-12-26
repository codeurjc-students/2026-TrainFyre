package es.codeurjc.students.trainfyre.security.domain;

import org.jmolecules.architecture.hexagonal.SecondaryPort;

/** Counts the attempts that each subject makes, for example an account or a connection, and stops the ones past a limit. */
@SecondaryPort
public interface AttemptLimiter {

    /**
     * Checks, without counting anything, that {@code subject} can still try.
     *
     * @throws TooManyAttemptsException if it has used all its attempts
     */
    void assertAllowed(AttemptLimit limit, String subject);

    /**
     * Counts an attempt of {@code subject}.
     *
     * @throws TooManyAttemptsException if it had already used all its attempts
     */
    void count(AttemptLimit limit, String subject);
}
