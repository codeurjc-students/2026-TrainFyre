package es.codeurjc.students.trainfyre;

import liquibase.Contexts;
import liquibase.LabelExpression;
import liquibase.Liquibase;
import liquibase.database.jvm.JdbcConnection;
import liquibase.exception.LiquibaseException;
import liquibase.resource.ClassLoaderResourceAccessor;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Updates a database that version 0.2.0 created and filled, as a server does when it installs a new version.
 */
@Testcontainers
class UpgradeFromVersion020IntegrationTest {

    @Container
    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine");

    private static JdbcTemplate jdbcTemplate;

    @BeforeAll
    static void updateADatabaseOfVersion020() throws SQLException, LiquibaseException {
        DriverManagerDataSource dataSource =
                new DriverManagerDataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
        jdbcTemplate = new JdbcTemplate(dataSource);

        try (Connection connection = dataSource.getConnection()) {
            Liquibase liquibase = new Liquibase("db/changelog/db.changelog-master.yaml",
                    new ClassLoaderResourceAccessor(), new JdbcConnection(connection));
            int changeSetsOfVersion020 = (int) liquibase.getDatabaseChangeLog().getChangeSets().stream()
                    .filter(changeSet -> changeSet.getId().startsWith("0.2.0-")).count();
            liquibase.update(changeSetsOfVersion020, new Contexts(), new LabelExpression());

            insertIncidence("finished-renfe", "renfe", 5, "now() - interval '2 days'");
            insertIncidence("finished-emt", "emt-madrid", 1314, "now() - interval '2 days'");
            insertIncidence(null, "metro-madrid", 3, "now() + interval '2 days'");

            liquibase.update(new Contexts(), new LabelExpression());
        }
    }

    private static void insertIncidence(String externalId, String provider, int version, String endsAt) {
        jdbcTemplate.update("""
                insert into incidence (id, version, external_id, map_provider, map_external_id, line_external_ids, timestamp,
                                       duration, name, summary, severity, cause, ends_at)
                values (gen_random_uuid(), ?, ?, ?, 'madrid', '{1}', now() - interval '3 days', 0, 'Name', 'Summary', 'LOW', 'OTHER', %s)
                """.formatted(endsAt), version, externalId, provider);
    }

    private static Map<String, Object> incidenceOf(String provider) {
        return jdbcTemplate.queryForMap("select * from incidence where map_provider = ?", provider);
    }

    @Test
    void shouldGiveTheMadridZoneToTheIncidencesOfTheProvidersOfMadridAndUtcToTheRest() {
        assertThat(incidenceOf("renfe")).containsEntry("zone_id", "Europe/Madrid");
        assertThat(incidenceOf("emt-madrid")).containsEntry("zone_id", "Europe/Madrid");
        assertThat(incidenceOf("metro-madrid")).containsEntry("zone_id", "UTC");
    }

    /** The log of alerts sent has the versions, so starting again at 0 would find the next changes already told. */
    @Test
    void shouldContinueTheRevisionsWhereTheVersionsWereSoNoLaterChangeLooksAlreadyTold() {
        assertThat(incidenceOf("renfe")).containsEntry("revision", 5L);
        assertThat(incidenceOf("emt-madrid")).containsEntry("revision", 1314L);
        assertThat(incidenceOf("metro-madrid")).containsEntry("revision", 3L).containsEntry("open_ended", false);
    }

    @Test
    void shouldStillAcceptWhatVersion020WritesSoItCanBeInstalledAgain() {
        insertIncidence("written-by-0.2.0", "adif", 0, "now()");

        assertThat(incidenceOf("adif"))
                .containsEntry("zone_id", "UTC").containsEntry("open_ended", false).containsEntry("revision", 0L);
    }
}
