package es.codeurjc.students.trainfyre.users.domain;

/**
 * Whoever asks for a change that needs the current password of the account does not know it.
 */
public class WrongCurrentPasswordException extends RuntimeException {

    public WrongCurrentPasswordException() {
        super("the current password is not correct");
    }
}
