package es.codeurjc.students.trainfyre.users.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.security.domain.Role;
import es.codeurjc.students.trainfyre.users.domain.AlertSubscription;
import es.codeurjc.students.trainfyre.users.domain.LinkToken;
import es.codeurjc.students.trainfyre.users.domain.User;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.DayOfWeek;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static es.codeurjc.students.trainfyre.users.AlertSubscriptionTestBuilder.anAlertSubscription;
import static es.codeurjc.students.trainfyre.users.UserFixtures.CONFIRMED;
import static es.codeurjc.students.trainfyre.users.UserFixtures.passwordOf;
import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
@Import({
        UserJPARepository.class,
        UserJPARepositoryIntegrationTest.DatabaseConfiguration.class
})
class UserJPARepositoryIntegrationTest {

    @Autowired
    private UserJPARepository adapter;

    @Autowired
    private SpringDataUserRepository repository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    void saveShouldPersistNewUserWithSubscription() {
        var subscription = anAlertSubscription().withLines(1L, 2L).withDays(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY).build();
        var user = confirmedUser(new EmailAddress("pablo@trainfyre.test"));
        user.addAlertSubscription(subscription);

        adapter.save(user);

        entityManager.flush();
        entityManager.clear();

        var persistedUser = repository.findById(user.getId())
                .orElseThrow(() -> new AssertionError(
                        "Expected the user to be persisted"
                ))
                .toDomain();

        assertAll(
                () -> assertEquals(user.getId(), persistedUser.getId()),
                () -> assertEquals(
                        user.getEmail(),
                        persistedUser.getEmail()
                ),
                () -> assertEquals(
                        user.getPassword().hash(),
                        persistedUser.getPassword().hash()
                ),
                () -> assertEquals(
                        List.of(subscription),
                        persistedUser.getAlertSubscriptions()
                )
        );
    }

    @Test
    void saveShouldRejectNullUser() {
        assertThrows(
                NullPointerException.class,
                () -> adapter.save(null)
        );
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @ValueSource(strings = {
            "unchanged user",
            "updated credentials",
            "added subscription",
            "removed subscription",
            "removed all subscriptions"
    })
    void saveShouldUpdateExistingUser(String scenario) {
        var firstSubscription = anAlertSubscription().build();
        var secondSubscription = anAlertSubscription().withLines(2L).withDays(DayOfWeek.WEDNESDAY).build();
        var user = confirmedUser(new EmailAddress("pablo@trainfyre.test"));
        user.addAlertSubscription(firstSubscription);
        user.addAlertSubscription(secondSubscription);

        adapter.save(user);

        entityManager.flush();
        entityManager.clear();

        var existingUser = repository.findById(user.getId())
                .orElseThrow(() -> new AssertionError(
                        "Expected the original user to be persisted"
                ))
                .toDomain();

        entityManager.clear();

        switch (scenario) {
            case "unchanged user" -> {
            }
            case "updated credentials" -> {
                existingUser.requestEmailChange(new EmailAddress("updated@trainfyre.test"),
                        LinkToken.hashOf("token"), REGISTERED_AT);
                existingUser.changePassword("updated-encoded-password", REGISTERED_AT);
            }
            case "added subscription" -> existingUser.addAlertSubscription(
                    anAlertSubscription().withLines(3L).withDays(DayOfWeek.FRIDAY).build()
            );
            case "removed subscription" ->
                    existingUser.deleteAlertSubscription(firstSubscription);
            case "removed all subscriptions" -> {
                existingUser.deleteAlertSubscription(firstSubscription);
                existingUser.deleteAlertSubscription(secondSubscription);
            }
            default -> throw new AssertionError(
                    "Unexpected scenario: " + scenario
            );
        }

        var expectedId = existingUser.getId();
        var expectedEmail = existingUser.getEmail();
        var expectedPassword = existingUser.getPassword().hash();
        var expectedSubscriptions = existingUser.getAlertSubscriptions();

        adapter.save(existingUser);

        entityManager.flush();
        entityManager.clear();

        var persistedUser = repository.findById(expectedId)
                .orElseThrow(() -> new AssertionError(
                        "Expected the updated user to be persisted"
                ))
                .toDomain();

        assertAll(
                () -> assertEquals(expectedId, persistedUser.getId()),
                () -> assertEquals(
                        expectedEmail,
                        persistedUser.getEmail()
                ),
                () -> assertEquals(
                        expectedPassword,
                        persistedUser.getPassword().hash()
                ),
                () -> assertEquals(
                        expectedSubscriptions,
                        persistedUser.getAlertSubscriptions()
                )
        );
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @ValueSource(strings = {
            "unchanged user without subscriptions",
            "unchanged user with subscriptions",
            "added subscription",
            "removed subscription",
            "removed all subscriptions"
    })
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void saveShouldAdvanceUserVersionAfterCommit(String scenario) {
        var user = newTestUser();
        var first = subscription(1L);
        var second = subscription(2L);

        if (!scenario.equals("unchanged user without subscriptions")) {
            user.addAlertSubscription(first);
            user.addAlertSubscription(second);
        }

        try {
            newTransaction().executeWithoutResult(status ->
                    adapter.save(user)
            );

            var existingUser = loadUser(user.getId());
            var originalVersion = existingUser.getVersion();

            assertNotNull(originalVersion);

            switch (scenario) {
                case "unchanged user without subscriptions",
                     "unchanged user with subscriptions" -> {
                }
                case "added subscription" ->
                        existingUser.addAlertSubscription(subscription(3L));
                case "removed subscription" ->
                        existingUser.deleteAlertSubscription(first);
                case "removed all subscriptions" -> {
                    existingUser.deleteAlertSubscription(first);
                    existingUser.deleteAlertSubscription(second);
                }
                default -> throw new AssertionError(
                        "Unexpected scenario: " + scenario
                );
            }

            var expectedSubscriptions =
                    existingUser.getAlertSubscriptions();

            newTransaction().executeWithoutResult(status ->
                    adapter.save(existingUser)
            );

            var persistedUser = loadUser(user.getId());

            assertNotNull(persistedUser.getVersion());

            assertAll(
                    () -> assertTrue(
                            persistedUser.getVersion() > originalVersion,
                            "Saving an existing aggregate must advance its version"
                    ),
                    () -> assertEquals(
                            user.getEmail(),
                            persistedUser.getEmail()
                    ),
                    () -> assertEquals(
                            user.getPassword().hash(),
                            persistedUser.getPassword().hash()
                    ),
                    () -> assertEquals(
                            expectedSubscriptions,
                            persistedUser.getAlertSubscriptions()
                    )
            );
        } finally {
            deleteTestUser(user.getId());
        }
    }

    @ParameterizedTest(name = "[{index}] replaceWithEmptyList={0}")
    @ValueSource(booleans = {false, true})
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void saveShouldDeleteReplacedSubscriptionsAndTheirCollectionRows(
            boolean replaceWithEmptyList
    ) {
        var user = newTestUser();
        user.addAlertSubscription(subscription(1L));
        user.addAlertSubscription(subscription(2L));

        try {
            newTransaction().executeWithoutResult(status ->
                    adapter.save(user)
            );

            List<UUID> originalSubscriptionIds =
                    newTransaction().execute(status ->
                            repository.findById(user.getId())
                                    .orElseThrow()
                                    .getAlertSubscriptions()
                                    .stream()
                                    .map(AlertSubscriptionEntity::getId)
                                    .toList()
                    );

            assertEquals(2, originalSubscriptionIds.size());

            var existingUser = loadUser(user.getId());

            for (var current : existingUser.getAlertSubscriptions()) {
                existingUser.deleteAlertSubscription(current);
            }

            if (!replaceWithEmptyList) {
                existingUser.addAlertSubscription(subscription(3L));
            }

            var expectedSubscriptions =
                    existingUser.getAlertSubscriptions();

            newTransaction().executeWithoutResult(status ->
                    adapter.save(existingUser)
            );

            var persistedUser = loadUser(user.getId());

            assertEquals(
                    expectedSubscriptions,
                    persistedUser.getAlertSubscriptions()
            );

            newTransaction().executeWithoutResult(status -> {
                for (UUID originalId : originalSubscriptionIds) {
                    assertSubscriptionRowsWereDeleted(originalId);
                }

                assertEquals(
                        replaceWithEmptyList ? 0L : 1L,
                        countRows(
                                """
                                select count(*)
                                from user_alert_subscriptions
                                where user_id = ?1
                                """,
                                user.getId()
                        )
                );
            });
        } finally {
            deleteTestUser(user.getId());
        }
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void saveShouldRejectConcurrentSubscriptionReplacementAndPreserveWinner() {
        var user = newTestUser();
        var winningSubscription = subscription(1L);
        var rejectedSubscription = subscription(2L);

        try {
            newTransaction().executeWithoutResult(status ->
                    adapter.save(user)
            );

            var initialUser = loadUser(user.getId());
            var initialVersion = initialUser.getVersion();

            assertNotNull(initialVersion);

            assertThrows(
                    OptimisticLockingFailureException.class,
                    () -> newTransaction().executeWithoutResult(
                            firstTransaction -> {
                                var firstUser =
                                        repository.findById(user.getId())
                                                .orElseThrow()
                                                .toDomain();

                                assertEquals(
                                        initialVersion,
                                        firstUser.getVersion()
                                );

                                newTransaction().executeWithoutResult(
                                        secondTransaction -> {
                                            var secondUser =
                                                    repository.findById(
                                                                    user.getId()
                                                            )
                                                            .orElseThrow()
                                                            .toDomain();

                                            assertEquals(
                                                    firstUser.getVersion(),
                                                    secondUser.getVersion()
                                            );

                                            secondUser.addAlertSubscription(
                                                    winningSubscription
                                            );

                                            adapter.save(secondUser);
                                        }
                                );

                                firstUser.addAlertSubscription(
                                        rejectedSubscription
                                );

                                adapter.save(firstUser);
                            }
                    )
            );

            var persistedUser = loadUser(user.getId());

            assertNotNull(persistedUser.getVersion());

            assertAll(
                    () -> assertEquals(
                            List.of(winningSubscription),
                            persistedUser.getAlertSubscriptions()
                    ),
                    () -> assertEquals(
                            initialUser.getEmail(),
                            persistedUser.getEmail()
                    ),
                    () -> assertEquals(
                            initialUser.getPassword().hash(),
                            persistedUser.getPassword().hash()
                    ),
                    () -> assertTrue(
                            persistedUser.getVersion() > initialVersion
                    )
            );

            newTransaction().executeWithoutResult(status -> {
                assertEquals(
                        1L,
                        countRows(
                                """
                                select count(*)
                                from user_alert_subscriptions
                                where user_id = ?1
                                """,
                                user.getId()
                        )
                );

                assertEquals(
                        0L,
                        countRows(
                                """
                                select count(*)
                                from user_alert_subscription_lines l
                                join user_alert_subscriptions s
                                  on s.id = l.subscription_id
                                where s.user_id = ?1
                                  and l.line_id = 2
                                """,
                                user.getId()
                        ),
                        "The rejected subscription must not remain in the database"
                );
            });
        } finally {
            deleteTestUser(user.getId());
        }
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @ValueSource(strings = {
            "existing user without subscriptions",
            "existing user with ordered subscriptions",
            "missing user",
            "null id"
    })
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void findByIdShouldRespectItsContract(String scenario) {
        switch (scenario) {
            case "missing user" -> {
                assertThrows(
                        NoSuchElementException.class,
                        () -> adapter.findById(UUID.randomUUID(), User.class)
                );
                return;
            }
            case "null id" -> {
                assertThrows(
                        NullPointerException.class,
                        () -> adapter.findById(null, User.class)
                );
                return;
            }
            case "existing user without subscriptions",
                 "existing user with ordered subscriptions" -> {
            }
            default -> throw new AssertionError(
                    "Unexpected scenario: " + scenario
            );
        }

        var user = newTestUser();

        if (scenario.equals("existing user with ordered subscriptions")) {

            user.addAlertSubscription(
                    anAlertSubscription().withLines(3L, 4L).withDays(DayOfWeek.WEDNESDAY,
                                    DayOfWeek.FRIDAY).build()
            );

            user.addAlertSubscription(
                    anAlertSubscription().withLines(1L, 2L).withDays(DayOfWeek.MONDAY,
                                    DayOfWeek.THURSDAY).build()
            );
        }

        try {
            newTransaction().executeWithoutResult(status ->
                    adapter.save(user)
            );

            Long expectedVersion = newTransaction().execute(status ->
                    repository.findById(user.getId())
                            .orElseThrow()
                            .getVersion()
            );

            assertNotNull(expectedVersion);

            var foundUser = adapter.findById(user.getId(), User.class);

            assertNotNull(foundUser);

            assertAll(
                    () -> assertEquals(
                            user.getId(),
                            foundUser.getId()
                    ),
                    () -> assertEquals(
                            expectedVersion,
                            foundUser.getVersion()
                    ),
                    () -> assertEquals(
                            user.getEmail(),
                            foundUser.getEmail()
                    ),
                    () -> assertEquals(
                            user.getPassword().hash(),
                            foundUser.getPassword().hash()
                    ),
                    () -> assertEquals(
                            user.getAlertSubscriptions(),
                            foundUser.getAlertSubscriptions()
                    )
            );
        } finally {
            deleteTestUser(user.getId());
        }
    }

    private TransactionTemplate newTransaction() {
        var transaction = new TransactionTemplate(transactionManager);
        transaction.setPropagationBehavior(
                TransactionDefinition.PROPAGATION_REQUIRES_NEW
        );
        transaction.setIsolationLevel(
                TransactionDefinition.ISOLATION_READ_COMMITTED
        );
        return transaction;
    }

    private User loadUser(UUID id) {
        return newTransaction().execute(status ->
                repository.findById(id)
                        .orElseThrow(() -> new AssertionError(
                                "Expected the user to exist: " + id
                        ))
                        .toDomain()
        );
    }

    private static final Instant REGISTERED_AT = Instant.parse("2026-12-21T10:00:00Z");

    @Test
    void saveShouldKeepTheAddressWaitingForConfirmationOfANewAccount() {
        var user = User.register(new EmailAddress("new@trainfyre.test"), "encoded-password",
                LinkToken.hashOf("token"), REGISTERED_AT);

        adapter.save(user);
        entityManager.flush();
        entityManager.clear();

        assertEquals(user.getVerification(), adapter.findById(user.getId(), User.class).getVerification());
    }

    @Test
    void saveShouldKeepTheChangeAConfirmedAccountWaitsFor() {
        var user = newTestUser();
        user.requestEmailChange(new EmailAddress("other@trainfyre.test"), LinkToken.hashOf("token"),
                REGISTERED_AT);

        adapter.save(user);
        entityManager.flush();
        entityManager.clear();

        var persisted = adapter.findById(user.getId(), User.class);
        assertEquals(user.getEmail(), persisted.getEmail());
        assertEquals(user.getVerification(), persisted.getVerification());
    }

    @Test
    void saveShouldKeepWhenThePasswordChanged() {
        var user = newTestUser();
        user.changePassword("new-encoded-password", REGISTERED_AT.plusSeconds(60));

        adapter.save(user);
        entityManager.flush();
        entityManager.clear();

        assertEquals(user.getPassword(), adapter.findById(user.getId(), User.class).getPassword());
    }

    @Test
    void findByRecoveryTokenHashShouldFindOnlyTheAccountThatAskedForThatLink() {
        String tokenHash = LinkToken.hashOf("recovery-" + UUID.randomUUID());
        var user = newTestUser();
        user.requestPasswordRecovery(tokenHash, REGISTERED_AT);
        adapter.save(user);
        entityManager.flush();
        entityManager.clear();

        var found = adapter.findByRecoveryTokenHash(tokenHash).orElseThrow();

        assertEquals(user.getId(), found.getId());
        assertEquals(user.getPassword(), found.getPassword());
        assertEquals(Optional.empty(), adapter.findByRecoveryTokenHash(LinkToken.hashOf("unknown")));
    }

    @Test
    void existsByEmailShouldTellWhetherAnAccountHasTheAddress() {
        var user = newTestUser();
        adapter.save(user);

        assertTrue(adapter.existsByEmail(user.getEmail()));
        assertFalse(adapter.existsByEmail(new EmailAddress("nobody@trainfyre.test")));
    }

    @Test
    void findByPendingTokenHashShouldFindOnlyTheAccountWaitingWithThatToken() {
        String tokenHash = LinkToken.hashOf("token-" + UUID.randomUUID());
        var user = User.register(new EmailAddress("waiting-" + UUID.randomUUID() + "@trainfyre.test"),
                "encoded-password", tokenHash, REGISTERED_AT);
        adapter.save(user);

        assertEquals(Optional.of(user.getId()), adapter.findByPendingTokenHash(tokenHash).map(User::getId));
        assertEquals(Optional.empty(), adapter.findByPendingTokenHash(LinkToken.hashOf("unknown")));
    }

    @Test
    void deleteUnconfirmedRegisteredUpToShouldDeleteOnlyOldAccountsNeverConfirmedWithTheirAlerts() {
        var expired = unconfirmedUser(REGISTERED_AT.minusSeconds(1));
        expired.addAlertSubscription(subscription(1L));
        var atTheLimit = unconfirmedUser(REGISTERED_AT);
        var recent = unconfirmedUser(REGISTERED_AT.plusSeconds(1));
        var confirmed = newTestUser();
        List.of(expired, atTheLimit, recent, confirmed).forEach(adapter::save);
        entityManager.flush();
        entityManager.clear();

        int deleted = adapter.deleteUnconfirmedRegisteredUpTo(REGISTERED_AT);
        entityManager.flush();
        entityManager.clear();

        assertEquals(2, deleted);
        assertFalse(repository.existsById(expired.getId()));
        assertFalse(repository.existsById(atTheLimit.getId()));
        assertTrue(repository.existsById(recent.getId()));
        assertTrue(repository.existsById(confirmed.getId()));
    }

    /** The first alert is one of the deleted: the rest have to keep their order without a gap. */
    @Test
    void deleteAlertsExpiredBeforeShouldDeleteOnlyTheExpiredOnesAndKeepTheRestInOrder() {
        Instant now = Instant.parse("2001-01-01T00:00:00Z");
        var mixed = newTestUser();
        var atTheLimit = anAlertSubscription().withLines(2L).withExpiration(now).build();
        var active = anAlertSubscription().withLines(4L).withExpiration(now.plusSeconds(1)).build();
        mixed.addAlertSubscription(anAlertSubscription().withLines(1L).withExpiration(now.minusSeconds(1)).build());
        mixed.addAlertSubscription(atTheLimit);
        mixed.addAlertSubscription(anAlertSubscription().withLines(3L).withExpiration(now.minusSeconds(1)).build());
        mixed.addAlertSubscription(active);
        var onlyExpired = newTestUser();
        onlyExpired.addAlertSubscription(anAlertSubscription().withLines(5L).withExpiration(now.minusSeconds(1)).build());
        List.of(mixed, onlyExpired).forEach(adapter::save);
        entityManager.flush();
        entityManager.clear();

        int deleted = adapter.deleteAlertsExpiredBefore(now);
        entityManager.flush();
        entityManager.clear();

        assertEquals(3, deleted);
        assertEquals(List.of(atTheLimit, active), adapter.findById(mixed.getId(), User.class).getAlertSubscriptions());
        assertTrue(adapter.findById(onlyExpired.getId(), User.class).getAlertSubscriptions().isEmpty());
        assertEquals(0, adapter.deleteAlertsExpiredBefore(now));
    }

    @Test
    void findWithAlertsOnAnyLineShouldFindOnlyTheAccountsWithAnAlertOnThoseLinesOnce() {
        long first = 9_001L;
        long second = 9_002L;
        var both = newTestUser();
        both.addAlertSubscription(subscription(first));
        both.addAlertSubscription(anAlertSubscription().withLines(first, second).withDays(DayOfWeek.FRIDAY).build());
        var other = newTestUser();
        other.addAlertSubscription(subscription(9_003L));
        var none = newTestUser();
        List.of(both, other, none).forEach(adapter::save);
        entityManager.flush();
        entityManager.clear();

        var found = adapter.findWithAlertsOnAnyLine(Set.of(first, second));

        assertEquals(List.of(both.getId()), found.stream().map(User::getId).toList());
        assertEquals(2, found.getFirst().getAlertSubscriptions().size());
        assertTrue(adapter.findWithAlertsOnAnyLine(Set.of()).isEmpty());
    }

    private static User unconfirmedUser(Instant registeredAt) {
        return User.register(new EmailAddress("unconfirmed-" + UUID.randomUUID() + "@trainfyre.test"),
                "encoded-password", LinkToken.hashOf(UUID.randomUUID().toString()), registeredAt);
    }

    private User newTestUser() {
        return confirmedUser(new EmailAddress("test-" + UUID.randomUUID() + "@trainfyre.test"));
    }

    private static User confirmedUser(EmailAddress email) {
        return User.reconstitute(UUID.randomUUID(), null, email, passwordOf("encoded-password"), Set.of(Role.USER),
                new ArrayList<>(), CONFIRMED);
    }

    private AlertSubscription subscription(long lineId) {

        return anAlertSubscription().withLines(lineId).build();
    }

    private void deleteTestUser(UUID id) {
        newTransaction().executeWithoutResult(status ->
                repository.findById(id).ifPresent(repository::delete)
        );
    }

    private long countRows(String sql, UUID id) {
        return ((Number) entityManager.createNativeQuery(sql)
                .setParameter(1, id)
                .getSingleResult())
                .longValue();
    }

    private void assertSubscriptionRowsWereDeleted(UUID subscriptionId) {
        assertAll(
                () -> assertEquals(
                        0L,
                        countRows(
                                """
                                select count(*)
                                from user_alert_subscriptions
                                where id = ?1
                                """,
                                subscriptionId
                        )
                ),
                () -> assertEquals(
                        0L,
                        countRows(
                                """
                                select count(*)
                                from user_alert_subscription_lines
                                where subscription_id = ?1
                                """,
                                subscriptionId
                        )
                ),
                () -> assertEquals(
                        0L,
                        countRows(
                                """
                                select count(*)
                                from user_alert_subscription_days
                                where subscription_id = ?1
                                """,
                                subscriptionId
                        )
                )
        );
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class DatabaseConfiguration {

        @Bean
        @ServiceConnection
        PostgreSQLContainer postgres() {
            return new PostgreSQLContainer("postgres:18-alpine");
        }
    }

    @ParameterizedTest(name = "[{index}] subscriptions={0}")
    @ValueSource(ints = {0, 1, 2})
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void deleteShouldRemoveUserAndItsSubscriptions(
            int subscriptionCount
    ) {
        var user = newTestUser();
        var otherUser = newTestUser();

        for (int i = 1; i <= subscriptionCount; i++) {
            user.addAlertSubscription(subscription(i));
        }

        otherUser.addAlertSubscription(subscription(1L));
        otherUser.addAlertSubscription(subscription(2L));

        try {
            newTransaction().executeWithoutResult(status -> {
                adapter.save(user);
                adapter.save(otherUser);
            });

            List<UUID> subscriptionIds = newTransaction().execute(status ->
                    repository.findById(user.getId())
                            .orElseThrow()
                            .getAlertSubscriptions()
                            .stream()
                            .map(AlertSubscriptionEntity::getId)
                            .toList()
            );

            assertNotNull(subscriptionIds);
            assertEquals(subscriptionCount, subscriptionIds.size());

            var otherUserBeforeDelete = loadUser(otherUser.getId());

            assertNull(adapter.delete(user.getId()));

            newTransaction().executeWithoutResult(status -> {
                assertTrue(
                        repository.findById(user.getId()).isEmpty(),
                        "The deleted user must not remain in the database"
                );

                assertEquals(
                        0L,
                        countRows(
                                """
                                select count(*)
                                from user_alert_subscriptions
                                where user_id = ?1
                                """,
                                user.getId()
                        )
                );

                for (UUID subscriptionId : subscriptionIds) {
                    assertSubscriptionRowsWereDeleted(subscriptionId);
                }
            });

            var otherUserAfterDelete = loadUser(otherUser.getId());

            assertAll(
                    () -> assertEquals(
                            otherUserBeforeDelete.getId(),
                            otherUserAfterDelete.getId()
                    ),
                    () -> assertEquals(
                            otherUserBeforeDelete.getVersion(),
                            otherUserAfterDelete.getVersion()
                    ),
                    () -> assertEquals(
                            otherUserBeforeDelete.getEmail(),
                            otherUserAfterDelete.getEmail()
                    ),
                    () -> assertEquals(
                            otherUserBeforeDelete.getPassword().hash(),
                            otherUserAfterDelete.getPassword().hash()
                    ),
                    () -> assertEquals(
                            otherUserBeforeDelete.getAlertSubscriptions(),
                            otherUserAfterDelete.getAlertSubscriptions()
                    )
            );
        } finally {
            try {
                deleteTestUser(user.getId());
            } finally {
                deleteTestUser(otherUser.getId());
            }
        }
    }

}
