package es.codeurjc.students.trainfyre;

import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Starts the application as production does: Liquibase creates the schema on an empty PostgreSQL and Hibernate only
 * validates it, so the context does not start if a change set is missing for a change of the entities.
 */
@SpringBootTest(properties = {"spring.liquibase.enabled=true", "spring.jpa.hibernate.ddl-auto=validate"})
@Import(DatabaseMigrationIntegrationTest.PostgresConfig.class)
class DatabaseMigrationIntegrationTest {

    @TestConfiguration(proxyBeanMethods = false)
    static class PostgresConfig {

        @Bean
        @ServiceConnection
        PostgreSQLContainer postgres() {
            return new PostgreSQLContainer("postgres:18-alpine");
        }
    }

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Test
    void shouldCreateASchemaThatMatchesEveryEntity() {
        assertThat(entityManagerFactory.getMetamodel().getEntities()).isNotEmpty();
        assertThat(jdbcTemplate.queryForObject("select count(*) from databasechangelog", Integer.class)).isPositive();
    }

    @Test
    void shouldKeepTheConstraintsThatTheAdaptersRecogniseByName() {
        List<String> constraints = jdbcTemplate.queryForList(
                "select constraint_name from information_schema.table_constraints where constraint_type = 'UNIQUE'", String.class);

        assertThat(constraints).contains(
                "uk_transport_map_source", "uk_line_map_external_id", "uk_incidence_external_id", "uk_users_email");
    }

    @Test
    void shouldNotCreateAnyAccountBecauseTheOnesOfTheSeedHavePublicPasswords() {
        assertThat(jdbcTemplate.queryForObject("select count(*) from users", Integer.class)).isZero();
    }
}
