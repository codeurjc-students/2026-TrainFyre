package es.codeurjc.students.trainfyre.users.domain;

/**
 * No account can choose another password with that token: it was never sent, it was replaced by a newer one, it was
 * already used or it has expired. The reason is not told apart, so a token cannot be probed.
 */
public class InvalidPasswordRecoveryException extends RuntimeException {

    public InvalidPasswordRecoveryException() {
        super("the recovery link is not valid or has expired");
    }
}
