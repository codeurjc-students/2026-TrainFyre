package es.codeurjc.students.trainfyre.statistics.infrastructure.out;

import es.codeurjc.students.trainfyre.statistics.domain.Incidence;
import es.codeurjc.students.trainfyre.statistics.domain.Occurrence;
import es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql.IncidenceCountCache;
import es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql.IncidenceJPARepository;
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
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Duration;
import java.time.ZonedDateTime;

import static es.codeurjc.students.trainfyre.statistics.IncidenceTestBuilder.anIncidence;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * What only the real database shows: the timestamps of PostgreSQL keep the instant but not the zone.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({
        IncidenceJPARepository.class,
        IncidenceCountCache.class,
        IncidencePostgresIntegrationTest.DatabaseConfiguration.class
})
class IncidencePostgresIntegrationTest {

    @TestConfiguration(proxyBeanMethods = false)
    static class DatabaseConfiguration {

        @Bean
        @ServiceConnection
        PostgreSQLContainer postgres() {
            return new PostgreSQLContainer("postgres:18-alpine");
        }
    }

    @Autowired
    private IncidenceJPARepository adapter;

    @Autowired
    private EntityManager entityManager;

    private Incidence reload(Incidence incidence) {
        entityManager.flush();
        entityManager.clear();
        return adapter.findById(incidence.getId(), Incidence.class);
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {
            "2026-03-27T12:37:00+01:00[Europe/Madrid]",
            "2026-07-01T08:00:00+02:00[Europe/Madrid]",
            "2026-10-25T02:30:00+02:00[Europe/Madrid]",
            "2026-10-25T02:30:00+01:00[Europe/Madrid]",
            "2026-03-27T12:37:00-04:00[America/New_York]",
            "2026-03-27T11:37:00Z"
    })
    void shouldReturnTheStartInTheZoneItWasReportedWith(String start) {
        ZonedDateTime startsAt = ZonedDateTime.parse(start);
        Incidence incidence = anIncidence().withOccurrence(new Occurrence(startsAt, Duration.ofHours(1))).build();
        adapter.save(incidence);

        ZonedDateTime stored = reload(incidence).getOccurrence().timestamp();

        assertThat(stored).isEqualTo(startsAt);
        assertThat(stored.getZone()).isEqualTo(startsAt.getZone());
    }

    @Test
    void shouldEndAtTheLocalTimeOfTheZoneWhenTheClocksChangeMeanwhile() {
        ZonedDateTime dayBeforeSummerTime = ZonedDateTime.parse("2026-03-28T12:00:00+01:00[Europe/Madrid]");
        Incidence incidence = anIncidence().withOccurrence(new Occurrence(dayBeforeSummerTime, Duration.ofDays(1))).build();
        adapter.save(incidence);

        assertThat(reload(incidence).getOccurrence().endsAt())
                .hasToString("2026-03-29T13:00+02:00[Europe/Madrid]");
    }

    @Test
    void shouldKeepTheRevisionAndThatTheEndIsNotKnown() {
        Occurrence openEnded = new Occurrence(ZonedDateTime.parse("2026-03-27T12:37:00+01:00[Europe/Madrid]"), Duration.ofHours(2), true);
        Incidence incidence = anIncidence().build();
        incidence.changeOccurrence(openEnded);
        adapter.save(incidence);

        Incidence stored = reload(incidence);

        assertThat(stored.getRevision()).isEqualTo(1L);
        assertThat(stored.getOccurrence()).isEqualTo(openEnded);
    }
}
