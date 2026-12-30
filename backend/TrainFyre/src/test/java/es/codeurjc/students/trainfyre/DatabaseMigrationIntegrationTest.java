package es.codeurjc.students.trainfyre;

import jakarta.persistence.EntityManagerFactory;
import liquibase.exception.LiquibaseException;
import liquibase.integration.spring.SpringLiquibase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Starts the application as production does: Liquibase creates the schema on an empty PostgreSQL and Hibernate only
 * validates it, so the context does not start if a change set is missing for a change of the entities.
 */
@SpringBootTest(properties = {"spring.liquibase.enabled=true", "spring.jpa.hibernate.ddl-auto=validate"})
@Import(PostgresTestConfiguration.class)
class DatabaseMigrationIntegrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private SpringLiquibase liquibase;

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

    @Test
    void shouldStoreTheWholeTextOfAnIncidence() {
        assertThat(jdbcTemplate.queryForObject("""
                select character_maximum_length from information_schema.columns
                where table_name = 'incidence' and column_name = 'summary'""", Integer.class)).isEqualTo(2000);
    }

    @Test
    void shouldDeleteTheStopsOfAMapWithItAlsoForAVersionThatDoesNotKnowThem() {
        UUID mapId = UUID.randomUUID();
        jdbcTemplate.update("""
                insert into transport_map (id, version, provider, external_id, name, timezone, last_updated_at)
                values (?, 0, 'renfe', ?, 'Map', 'Europe/Madrid', now())""", mapId, mapId.toString());
        jdbcTemplate.update("insert into stop (map_id, external_id, name, latitude, longitude) values (?, 'A', 'Alfa', 40.0, -3.0)", mapId);

        jdbcTemplate.update("delete from transport_map where id = ?", mapId);

        assertThat(jdbcTemplate.queryForObject("select count(*) from stop where map_id = ?", Integer.class, mapId)).isZero();
    }

    static Stream<Arguments> storedIncidencesAndWhetherTheirEndIsUnknown() {
        String works = "Desde el 21 de diciembre a fin de obras, la línea 39 traslada su parada.";
        String notice = "Entran en vigor nuevos horarios.";

        return Stream.of(
                Arguments.of("EMT works with a made up end", "emt-madrid", "ext", works, "LOW", Duration.ofDays(365), true),
                Arguments.of("EMT works in capital letters and with the article", "emt-madrid", "ext", "Del 18 A FIN DE LAS OBRAS, se desvía.", "LOW", Duration.ofDays(365), true),
                Arguments.of("EMT event with its hour", "emt-madrid", "ext", "De 20:00 horas a fin de evento, se desvía.", "MODERATE", Duration.ofDays(365), false),
                Arguments.of("EMT works that are over", "emt-madrid", "ext", works, "LOW", Duration.ofHours(1), false),
                Arguments.of("notice without duration", "renfe", "ext", notice, "INFORMATIONAL", Duration.ZERO, true),
                Arguments.of("notice with its dates", "renfe", "ext", notice, "INFORMATIONAL", Duration.ofDays(365), false),
                Arguments.of("other incidence without duration", "renfe", "ext", notice, "LOW", Duration.ZERO, false),
                Arguments.of("notice written by an administrator", "renfe", null, notice, "INFORMATIONAL", Duration.ZERO, false));
    }

    @ParameterizedTest(name = "{0}: {6}")
    @MethodSource("storedIncidencesAndWhetherTheirEndIsUnknown")
    void shouldMarkTheStoredIncidencesWhoseEndNobodyAnnounced(String scenario, String provider, String externalId, String summary,
                                                              String severity, Duration duration, boolean openEnded) throws LiquibaseException {
        UUID id = UUID.randomUUID();
        OffsetDateTime start = OffsetDateTime.now().minusDays(1);
        jdbcTemplate.update("""
                insert into incidence (id, external_id, map_provider, map_external_id, line_external_ids, timestamp, duration, name,
                                       summary, severity, cause, ends_at)
                values (?, ?, ?, 'map', '{39}', ?, ?, 'Aviso', ?, ?, 'OTHER', ?)""",
                id, externalId == null ? null : externalId + id, provider, start, duration.toNanos(), summary, severity, start.plus(duration));

        // The change set already ran on the empty database: forgetting it makes Liquibase run it again on this data.
        jdbcTemplate.update("delete from databasechangelog where id = '0.2.2-incidences-without-a-known-end'");
        liquibase.afterPropertiesSet();

        assertThat(jdbcTemplate.queryForObject("select open_ended from incidence where id = ?", Boolean.class, id)).isEqualTo(openEnded);
        assertThat(jdbcTemplate.queryForObject("select revision from incidence where id = ?", Long.class, id)).isZero();
    }

    @ParameterizedTest(name = "{0}: «{1}» is named «{2}»")
    @CsvSource({
            "emt-madrid, Obras: Marianistas. Afectadas 3 líneas de EMT., Obras: Marianistas",
            "emt-madrid, Obras: Calle Ciclón. Afectada línea 105 de EMT., Obras: Calle Ciclón",
            "emt-madrid, CORTE EN SOL. AFECTADAS 3 LÍNEAS DE EMT, CORTE EN SOL",
            "emt-madrid, Afectadas 3 líneas de EMT., Afectadas 3 líneas de EMT.",
            "emt-madrid, Obras en la plaza. Afectadas 14…, Obras en la plaza",
            "emt-madrid, Obras en la plaza. Afectadas 14 líneas de…, Obras en la plaza",
            "emt-madrid, Zona norte afectada por obras en la calle…, Zona norte afectada por obras en la calle…",
            "emt-madrid, Obras en Sol (afectadas 3 líneas de EMT), Obras en Sol (afectadas 3 líneas de EMT)",
            "emt-madrid, Corte. Afectadas todas las líneas de la zona afectada., Corte. Afectadas todas las líneas de la zona afectada.",
            "emt-madrid, Zona afectada por obras, Zona afectada por obras",
            "renfe, Obras. Afectadas 3 líneas de EMT., Obras. Afectadas 3 líneas de EMT."})
    void shouldLeaveOutOfTheStoredNamesTheLinesThatEmtCountsSoNobodyIsToldAboutThemAgain(String provider, String name, String newName)
            throws LiquibaseException {
        UUID id = UUID.randomUUID();
        jdbcTemplate.update("""
                insert into incidence (id, external_id, map_provider, map_external_id, line_external_ids, timestamp, duration, name,
                                       summary, severity, cause, ends_at)
                values (?, ?, ?, 'map', '{39}', now(), 0, ?, 'Resumen', 'LOW', 'OTHER', now())""", id, id.toString(), provider, name);

        jdbcTemplate.update("delete from databasechangelog where id = '1.0.0-names-of-emt-madrid-incidences'");
        liquibase.afterPropertiesSet();

        assertThat(jdbcTemplate.queryForObject("select name from incidence where id = ?", String.class, id)).isEqualTo(newName);
        assertThat(jdbcTemplate.queryForObject("select revision from incidence where id = ?", Long.class, id)).isZero();
    }
}
