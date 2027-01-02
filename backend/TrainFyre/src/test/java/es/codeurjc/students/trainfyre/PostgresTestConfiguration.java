package es.codeurjc.students.trainfyre;

import org.springframework.boot.jdbc.autoconfigure.JdbcConnectionDetails;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * An empty PostgreSQL database for each Spring context that imports it. The server is the same one for all the tests of
 * a process, because starting it takes longer than most of them; Testcontainers removes it when the process ends.
 */
@TestConfiguration(proxyBeanMethods = false)
public class PostgresTestConfiguration {

    /** Spring keeps the contexts open for the next tests, each one with its own pool of connections. */
    private static final PostgreSQLContainer SERVER = new PostgreSQLContainer("postgres:19-alpine")
            .withCommand("postgres", "-c", "fsync=off", "-c", "max_connections=500");

    private static final AtomicInteger DATABASES = new AtomicInteger();

    @Bean
    JdbcConnectionDetails database() {
        return newDatabase();
    }

    /** Creates an empty database, for the tests that do not start Spring. */
    static JdbcConnectionDetails newDatabase() {
        SERVER.start();
        String name = "test_" + DATABASES.incrementAndGet();
        new JdbcTemplate(new DriverManagerDataSource(SERVER.getJdbcUrl(), SERVER.getUsername(), SERVER.getPassword()))
                .execute("CREATE DATABASE " + name);
        return new Database("jdbc:postgresql://%s:%d/%s".formatted(SERVER.getHost(),
                SERVER.getMappedPort(PostgreSQLContainer.POSTGRESQL_PORT), name));
    }

    private record Database(String getJdbcUrl) implements JdbcConnectionDetails {

        @Override
        public String getUsername() {
            return SERVER.getUsername();
        }

        @Override
        public String getPassword() {
            return SERVER.getPassword();
        }
    }
}
