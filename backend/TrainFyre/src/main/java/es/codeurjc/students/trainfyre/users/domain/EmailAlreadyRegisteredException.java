package es.codeurjc.students.trainfyre.users.domain;

/**
 * Another account already has the address: an account can be registered with an address, or move to it, only while
 * no other account uses it.
 */
public class EmailAlreadyRegisteredException extends RuntimeException {

    public EmailAlreadyRegisteredException() {
        super("an account already has that email address");
    }
}
