package es.codeurjc.students.trainfyre.users.infrastructure.adapter.out.persistance.sql;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;


public interface SpringDataUserRepository extends JpaRepository<UserEntity, UUID> {

    Optional<UserEntity> findByEmail(String email);

    boolean existsByEmail(String email);

    @Query("select distinct u from UserEntity u join u.alertSubscriptions s join s.lines line where line in :lineIds")
    List<UserEntity> findWithAlertsOnAnyLine(@Param("lineIds") Collection<Long> lineIds);

    @Query("select distinct u from UserEntity u join u.alertSubscriptions s where s.expiration < :instant")
    List<UserEntity> findWithAlertsExpiredBefore(@Param("instant") Instant instant);

    Optional<UserEntity> findByPendingTokenHash(String pendingTokenHash);

    Optional<UserEntity> findByRecoveryTokenHash(String recoveryTokenHash);

    List<UserEntity> findByEmailConfirmedFalseAndRegisteredAtLessThanEqual(Instant instant);
}
