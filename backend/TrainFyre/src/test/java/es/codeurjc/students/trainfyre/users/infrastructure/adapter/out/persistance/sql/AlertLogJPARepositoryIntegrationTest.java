package es.codeurjc.students.trainfyre.users.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.PostgresTestConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/** Each test commits what it notes: what matters is what another transaction sees. */
@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({AlertLogJPARepository.class, PostgresTestConfiguration.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class AlertLogJPARepositoryIntegrationTest {

    private static final UUID INCIDENCE = UUID.randomUUID();
    private static final UUID ANA = UUID.randomUUID();
    private static final UUID LUIS = UUID.randomUUID();

    @Autowired
    private AlertLogJPARepository adapter;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @BeforeEach
    void registerTheRiders() {
        List.of(ANA, LUIS).forEach(id -> jdbc.update("""
                insert into users (id, email, password, email_confirmed, registered_at, password_changed_at, version)
                values (?, ?, 'hash', true, now(), now(), 0)""", id, id + "@trainfyre.test"));
    }

    @AfterEach
    void forgetThem() {
        jdbc.update("delete from user_incidence_alerts where incidence_id = ?", INCIDENCE);
        jdbc.update("delete from users where id in (?, ?)", ANA, LUIS);
    }

    @Test
    void shouldAnswerOnlyWhoWasNotToldYetAboutThatVersion() {
        assertThat(adapter.note(INCIDENCE, 0L, List.of(ANA))).containsExactly(ANA);

        assertThat(adapter.note(INCIDENCE, 0L, List.of(ANA, LUIS))).containsExactly(LUIS);
        assertThat(adapter.note(INCIDENCE, 0L, List.of(ANA, LUIS))).isEmpty();
        assertThat(adapter.note(INCIDENCE, 1L, List.of(ANA, LUIS))).containsExactlyInAnyOrder(ANA, LUIS);
    }

    @Test
    void shouldAnswerEachRiderToASingleOneOfTwoChangesNotedAtTheSameTime() throws Exception {
        CompletableFuture<Set<UUID>> second = new TransactionTemplate(transactionManager).execute(first -> {
            assertThat(adapter.note(INCIDENCE, 0L, List.of(ANA, LUIS))).containsExactlyInAnyOrder(ANA, LUIS);
            return CompletableFuture.supplyAsync(() -> adapter.note(INCIDENCE, 0L, List.of(LUIS, ANA)));
        });

        assertThat(second.get(10, TimeUnit.SECONDS)).isEmpty();
    }

    @Test
    void shouldLeaveOutAnAccountDeletedMeanwhile() {
        assertThat(adapter.note(INCIDENCE, 0L, List.of(UUID.randomUUID(), ANA))).containsExactly(ANA);
    }

    @Test
    void shouldAnswerNobodyWhenAskedAboutNobody() {
        assertThat(adapter.note(INCIDENCE, 0L, List.of())).isEmpty();
    }
}
