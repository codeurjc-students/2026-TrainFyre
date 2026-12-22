package es.codeurjc.students.trainfyre.users.domain;

/**
 * There is no address waiting to be confirmed with that token: it was never sent, it was replaced by a newer one,
 * it was already used or it has expired. The reason is not told apart, so a token cannot be probed.
 */
public class InvalidEmailConfirmationException extends RuntimeException {

    public InvalidEmailConfirmationException() {
        super("the confirmation link is not valid or has expired");
    }
}
