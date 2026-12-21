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
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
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
    public Optional<User> findByEmail(EmailAddress email) {
        Objects.requireNonNull(email, "email should not be null");

        return repository.findByEmail(email.value())
                .map(UserEntity::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByEmail(EmailAddress email) {
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<User> findByPendingTokenHash(String tokenHash) {
        throw new UnsupportedOperationException("not implemented yet");
    }

    @Override
    @Transactional
    public int deleteUnconfirmedRegisteredUpTo(Instant instant) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
