package es.codeurjc.students.trainfyre.users.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.users.application.port.out.UserPort;
import es.codeurjc.students.trainfyre.users.domain.User;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@RequiredArgsConstructor
@SecondaryAdapter
@Repository
public class UserJPARepository implements UserPort {

    private final SpringDataUserRepository repository;

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public Void delete(UUID id) {
        Objects.requireNonNull(id, "id should not be null");

        repository.deleteById(id);

        return null;
    }

    @Override
    @Transactional
    public void save(User user) {
        Objects.requireNonNull(user, "User should not be null");

        boolean existingUser = user.getVersion() != null;

        UserEntity managedEntity =
                repository.save(new UserEntity(user));

        if (existingUser) {
            entityManager.lock(
                    managedEntity,
                    LockModeType.OPTIMISTIC_FORCE_INCREMENT
            );
        }
    }


    @Override
    @Transactional(readOnly = true)
    public User findById(UUID id, Class<User> userClass) {
        Objects.requireNonNull(id, "id should not be null");

        return repository.findById(id)
                .map(UserEntity::toDomain)
                .orElseThrow(() ->
                        new NoSuchElementException("User not found: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsById(UUID id) {
        Objects.requireNonNull(id, "id should not be null");

        return repository.existsById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<User> findByEmail(EmailAddress email) {
        Objects.requireNonNull(email, "email should not be null");

        return repository.findByEmail(email.value())
                .map(UserEntity::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByEmail(EmailAddress email) {
        Objects.requireNonNull(email, "email should not be null");

        return repository.existsByEmail(email.value());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<User> findByPendingTokenHash(String tokenHash) {
        Objects.requireNonNull(tokenHash, "tokenHash should not be null");

        return repository.findByPendingTokenHash(tokenHash).map(UserEntity::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<User> findByRecoveryTokenHash(String tokenHash) {
        Objects.requireNonNull(tokenHash, "tokenHash should not be null");

        return repository.findByRecoveryTokenHash(tokenHash).map(UserEntity::toDomain);
    }

    @Override
    @Transactional
    public List<UUID> deleteUnconfirmedRegisteredUpTo(Instant instant) {
        Objects.requireNonNull(instant, "instant should not be null");

        // Entity by entity, not a bulk delete, so their roles and alerts are deleted too.
        var expired = repository.findByEmailConfirmedFalseAndRegisteredAtLessThanEqual(instant);
        repository.deleteAll(expired);
        return expired.stream().map(UserEntity::getId).toList();
    }

    @Override
    @Transactional
    public int deleteAlertsExpiredBefore(Instant instant) {
        Objects.requireNonNull(instant, "instant should not be null");

        // Through the list of each account, not a bulk delete, so the ones that stay keep their positions without gaps.
        return repository.findWithAlertsExpiredBefore(instant).stream()
                .mapToInt(user -> user.removeAlertsExpiredBefore(instant))
                .sum();
    }

    @Override
    @Transactional(readOnly = true)
    public List<User> findWithAlertsOnAnyLine(Set<Long> lineIds) {
        Objects.requireNonNull(lineIds, "lineIds should not be null");
        if (lineIds.isEmpty()) return List.of();

        return repository.findWithAlertsOnAnyLine(lineIds).stream().map(UserEntity::toDomain).toList();
    }
}
