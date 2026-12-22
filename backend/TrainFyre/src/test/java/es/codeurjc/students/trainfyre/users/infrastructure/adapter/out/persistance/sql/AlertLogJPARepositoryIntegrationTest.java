package es.codeurjc.students.trainfyre.users.infrastructure.adapter.out.persistance.sql;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({AlertLogJPARepository.class, AlertLogJPARepositoryIntegrationTest.DatabaseConfiguration.class})
class AlertLogJPARepositoryIntegrationTest {

    private static final UUID INCIDENCE = UUID.randomUUID();
    private static final UUID ANA = UUID.randomUUID();
    private static final UUID LUIS = UUID.randomUUID();

    @Autowired
    private AlertLogJPARepository adapter;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldTellWhoWasAlreadyToldAboutThatVersionOnly() {
        adapter.record(INCIDENCE, 0L, List.of(ANA));
        entityManager.flush();
        entityManager.clear();

        assertThat(adapter.alreadyAlerted(INCIDENCE, 0L, List.of(ANA, LUIS))).isEqualTo(Set.of(ANA));
        assertThat(adapter.alreadyAlerted(INCIDENCE, 1L, List.of(ANA, LUIS))).isEmpty();
        assertThat(adapter.alreadyAlerted(UUID.randomUUID(), 0L, List.of(ANA))).isEmpty();
    }

    @Test
    void shouldAnswerNobodyWhenAskedAboutNobody() {
        assertThat(adapter.alreadyAlerted(INCIDENCE, 0L, List.of())).isEmpty();
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class DatabaseConfiguration {

        @Bean
        @ServiceConnection
        PostgreSQLContainer postgres() {
            return new PostgreSQLContainer("postgres:18-alpine");
        }
    }
}
