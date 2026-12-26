package es.codeurjc.students.trainfyre.security.domain;

/** There are so many passwords waiting to be checked that one more would only make the rest wait longer. */
public class PasswordChecksBusyException extends RuntimeException {

    public PasswordChecksBusyException() {
        super("Too many passwords are waiting to be checked");
    }
}
