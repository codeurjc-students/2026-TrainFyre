package es.codeurjc.students.trainfyre;

import liquibase.Contexts;
import liquibase.LabelExpression;
import liquibase.Liquibase;
import liquibase.database.jvm.JdbcConnection;
import liquibase.exception.LiquibaseException;
import liquibase.resource.ClassLoaderResourceAccessor;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.jdbc.autoconfigure.JdbcConnectionDetails;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Updates a database that version 0.2.0 created and filled, as a server does when it installs a new version.
 */
class UpgradeFromVersion020IntegrationTest {

    private static final UUID DELETED_ACCOUNT = UUID.randomUUID();

    private static JdbcTemplate jdbcTemplate;

    @BeforeAll
    static void updateADatabaseOfVersion020() throws SQLException, LiquibaseException {
        JdbcConnectionDetails database = PostgresTestConfiguration.newDatabase();
        DriverManagerDataSource dataSource =
                new DriverManagerDataSource(database.getJdbcUrl(), database.getUsername(), database.getPassword());
        jdbcTemplate = new JdbcTemplate(dataSource);

        try (Connection connection = dataSource.getConnection()) {
            Liquibase liquibase = new Liquibase("db/changelog/db.changelog-master.yaml",
                    new ClassLoaderResourceAccessor(), new JdbcConnection(connection));
            int changeSetsOfVersion020 = (int) liquibase.getDatabaseChangeLog().getChangeSets().stream()
                    .filter(changeSet -> changeSet.getId().startsWith("0.2.0-")).count();
            liquibase.update(changeSetsOfVersion020, new Contexts(), new LabelExpression());

            insertIncidence("finished-renfe", "renfe", 5, "now() - interval '2 days'");
            insertIncidence("finished-emt", "emt-madrid", 1314, "now() - interval '2 days'");
            insertIncidence("active-renfe", "renfe", 7, "now() + interval '2 days'");
            insertIncidence(null, "renfe", 0, "now() + interval '2 days'");
            insertIncidence("active-emt", "emt-madrid", 9, "now() + interval '2 days'");
            insertIncidence(null, "emt-madrid", 0, "now() + interval '2 days'");
            insertIncidence("active-metro", "metro-madrid", 3, "now() + interval '2 days'");

            insertAccount("registered-with-0.2.0@trainfyre.test");
            insertAccount("told-with-0.2.0@trainfyre.test");
            noteAlertSentTo(idOf("told-with-0.2.0@trainfyre.test"));
            noteAlertSentTo(DELETED_ACCOUNT);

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

    private static void insertAccount(String email) {
        jdbcTemplate.update("""
                insert into users (id, version, email, password, registered_at, email_confirmed)
                values (gen_random_uuid(), 0, ?, 'hash', timestamp with time zone '2026-12-01 10:00:00+00', true)""", email);
    }

    private static UUID idOf(String email) {
        return jdbcTemplate.queryForObject("select id from users where email = ?", UUID.class, email);
    }

    private static void noteAlertSentTo(UUID userId) {
        jdbcTemplate.update("""
                insert into user_incidence_alerts (incidence_id, user_id, incidence_version) values (gen_random_uuid(), ?, 0)""", userId);
    }

    private static int alertsSentTo(UUID userId) {
        return jdbcTemplate.queryForObject("select count(*) from user_incidence_alerts where user_id = ?", Integer.class, userId);
    }

    private static Map<String, Object> incidence(String externalId) {
        return jdbcTemplate.queryForMap("select * from incidence where external_id = ?", externalId);
    }

    @Test
    void shouldGiveTheMadridZoneToTheIncidencesOfTheProvidersOfMadridAndUtcToTheRest() {
        assertThat(incidence("finished-renfe")).containsEntry("zone_id", "Europe/Madrid");
        assertThat(incidence("finished-emt")).containsEntry("zone_id", "Europe/Madrid");
        assertThat(incidence("active-metro")).containsEntry("zone_id", "UTC");
    }

    /** The log of alerts sent has the versions, so starting again at 0 would find the next changes already told. */
    @Test
    void shouldContinueTheRevisionsWhereTheVersionsWereSoNoLaterChangeLooksAlreadyTold() {
        assertThat(incidence("finished-renfe")).containsEntry("revision", 5L);
        assertThat(incidence("finished-emt")).containsEntry("revision", 1314L);
        assertThat(incidence("active-metro")).containsEntry("revision", 3L).containsEntry("open_ended", false);
    }

    /** The feeds give them again in the next poll: one for each notice of EMT and for each window of Renfe. */
    @ParameterizedTest(name = "{0}")
    @CsvSource({"emt-madrid, finished-emt", "renfe, finished-renfe"})
    void shouldForgetTheActiveIncidencesOfTheFeedsButNotTheFinishedOnesNorTheOnesCreatedByHand(String provider, String finished) {
        assertThat(jdbcTemplate.queryForList("select external_id from incidence where map_provider = ?", String.class, provider))
                .containsExactlyInAnyOrder(finished, null);
    }

    @Test
    void shouldTakeThePasswordOfTheAccountsAsTheOneTheyRegisteredWith() {
        assertThat(jdbcTemplate.queryForObject("""
                select password_changed_at = registered_at from users where email = 'registered-with-0.2.0@trainfyre.test'""",
                Boolean.class)).isTrue();
    }

    @Test
    void shouldForgetTheAlertsSentToTheAccountsThatWereAlreadyDeleted() {
        assertThat(alertsSentTo(DELETED_ACCOUNT)).isZero();
        assertThat(alertsSentTo(idOf("told-with-0.2.0@trainfyre.test"))).isEqualTo(1);
    }

    @Test
    void shouldForgetTheAlertsSentToAnAccountWhenItIsDeleted() {
        insertAccount("leaving@trainfyre.test");
        UUID leaving = idOf("leaving@trainfyre.test");
        noteAlertSentTo(leaving);

        jdbcTemplate.update("delete from users where id = ?", leaving);

        assertThat(alertsSentTo(leaving)).isZero();
    }

    @Test
    void shouldStillAcceptWhatVersion020WritesSoItCanBeInstalledAgain() {
        insertIncidence("written-by-0.2.0", "adif", 0, "now()");
        insertAccount("written-by-0.2.0@trainfyre.test");

        assertThat(incidence("written-by-0.2.0"))
                .containsEntry("zone_id", "UTC").containsEntry("open_ended", false).containsEntry("revision", 0L);
    }
}
