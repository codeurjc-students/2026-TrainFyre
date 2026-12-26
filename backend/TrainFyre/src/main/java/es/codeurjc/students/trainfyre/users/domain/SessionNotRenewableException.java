package es.codeurjc.students.trainfyre.users.domain;

/**
 * The session has to end: it has lasted as long as it can or the password has changed since it signed in. The reason
 * is not told apart, because the answer is the same: signing in again.
 */
public class SessionNotRenewableException extends RuntimeException {

    public SessionNotRenewableException() {
        super("the session can no longer be renewed");
    }
}
