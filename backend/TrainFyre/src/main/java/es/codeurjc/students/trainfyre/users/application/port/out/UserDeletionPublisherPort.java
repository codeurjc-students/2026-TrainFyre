package es.codeurjc.students.trainfyre.users.application.port.out;

import es.codeurjc.students.trainfyre.users.domain.event.UserDeleted;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

/**
 * Tells the rest of the system that an account no longer exists.
 */
@SecondaryPort
public interface UserDeletionPublisherPort {

    /** @throws NullPointerException if {@code event} is {@code null} */
    void publish(UserDeleted event);
}
