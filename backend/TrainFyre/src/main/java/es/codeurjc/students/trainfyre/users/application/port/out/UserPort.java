package es.codeurjc.students.trainfyre.users.application.port.out;

import es.codeurjc.students.trainfyre.common.DeletePort;
import es.codeurjc.students.trainfyre.common.EntityPort;
import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.users.domain.User;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@SecondaryPort
public interface UserPort extends EntityPort<User, UUID>, DeletePort<UUID> {

    boolean existsById(UUID id);

    Optional<User> findByEmail(EmailAddress email);

    boolean existsByEmail(EmailAddress email);

    /** The account waiting for an address to be confirmed with the token of {@code tokenHash}, if any. */
    Optional<User> findByPendingTokenHash(String tokenHash);

    /** The account whose password can be recovered with the token of {@code tokenHash}, if any. */
    Optional<User> findByRecoveryTokenHash(String tokenHash);

    /**
     * Deletes the accounts never confirmed that were registered at or before {@code instant}, with their alerts.
     *
     * @return the ids of the accounts deleted
     */
    List<UUID> deleteUnconfirmedRegisteredUpTo(Instant instant);

    /**
     * Deletes the alert subscriptions of any account that expired before {@code instant}, and nothing else of the account.
     *
     * @return how many alert subscriptions were deleted
     */
    int deleteAlertsExpiredBefore(Instant instant);

    /** The accounts with at least one alert subscription to any of {@code lineIds}, with all their alerts. */
    List<User> findWithAlertsOnAnyLine(Set<Long> lineIds);
}
