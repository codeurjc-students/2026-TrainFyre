package es.codeurjc.students.trainfyre.users.application.port.out;

import es.codeurjc.students.trainfyre.common.DeletePort;
import es.codeurjc.students.trainfyre.common.EntityPort;
import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.users.domain.User;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@SecondaryPort
public interface UserPort extends EntityPort<User, UUID>, DeletePort<UUID> {

    Optional<User> findByEmail(EmailAddress email);

    boolean existsByEmail(EmailAddress email);

    /** The account waiting for an address to be confirmed with the token of {@code tokenHash}, if any. */
    Optional<User> findByPendingTokenHash(String tokenHash);

    /**
     * Deletes the accounts never confirmed that were registered at or before {@code instant}, with their alerts.
     *
     * @return how many accounts were deleted
     */
    int deleteUnconfirmedRegisteredUpTo(Instant instant);
}
