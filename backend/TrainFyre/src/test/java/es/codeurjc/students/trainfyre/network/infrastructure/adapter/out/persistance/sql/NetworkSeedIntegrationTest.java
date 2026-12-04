package es.codeurjc.students.trainfyre.network.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.network.domain.DataSource;
import es.codeurjc.students.trainfyre.network.domain.Line;
import es.codeurjc.students.trainfyre.network.domain.LineType;
import es.codeurjc.students.trainfyre.network.domain.TransportMap;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.jdbc.Sql;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The development seed of maps and lines must load into the generated schema and match the incidence seeds, so
 * the incidences of the development profile always point to maps and lines that exist, and the live incidences
 * are still running when the application starts.
 */
@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({
        TransportMapJPARepository.class,
        NetworkSeedIntegrationTest.DatabaseConfiguration.class
})
@Sql({
        "/seed/network-postgresql.sql",
        "/seed/incidences-postgresql.sql",
        "/seed/incidences-live-postgresql.sql"
})
class NetworkSeedIntegrationTest {

    /** The provider of each map of the seed: the fictional ones and the real ones, which follow the codes of their providers: Renfe commuter rail and EMT Madrid buses. */
    private static final Map<String, String> PROVIDERS = Map.of("1", "seed", "madrid", "emt-madrid", "10", "renfe");

    @Autowired
    private TransportMapJPARepository repository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldLoadMetroBusAndCommuterRailMapsWithTheirLines() {
        Map<String, Integer> lineCounts = Map.of("1", 8, "madrid", 238, "10", 9);
        Map<String, LineType> types = Map.of("1", LineType.METRO, "madrid", LineType.BUS, "10", LineType.RAIL);

        lineCounts.forEach((externalId, expectedLines) -> {
            TransportMap map = repository.findBySource(new DataSource(PROVIDERS.get(externalId), externalId)).orElseThrow();

            assertThat(map.linesByExternalId()).hasSize(expectedLines)
                    .extracting(Line::getType).containsOnly(types.get(externalId));
        });
    }

    @Test
    void shouldLoadLinesWhoseExternalIdsFollowTheNumberingOfTheIncidences() {
        Map<String, List<String>> externalIds = Map.of("1", List.of("101", "108"), "madrid", List.of("001", "898"),
                "10", List.of("C1", "C9"));

        externalIds.forEach((mapId, bounds) -> {
            TransportMap map = repository.findBySource(new DataSource(PROVIDERS.get(mapId), mapId)).orElseThrow();
            List<String> lines = map.linesByExternalId().stream().map(Line::getExternalId)
                    .sorted().collect(Collectors.toList());

            assertThat(lines).startsWith(bounds.get(0)).endsWith(bounds.get(1));
        });
    }

    @Test
    void shouldLoadTheEmtLinesWithTheirRealNumberAndRoute() {
        TransportMap map = repository.findBySource(new DataSource("emt-madrid", "madrid")).orElseThrow();

        assertThat(map.linesByExternalId()).filteredOn(line -> line.getExternalId().equals("027"))
                .singleElement().satisfies(line -> {
                    assertThat(line.getName().shortName()).isEqualTo("27");
                    assertThat(line.getName().longName()).isEqualTo("Glorieta de Embajadores - Plaza de Castilla");
                });
    }

    @Test
    void shouldHaveEveryLineReferencedByAnIncidenceInItsMap() {
        Number missing = (Number) entityManager.createNativeQuery("""
                SELECT count(*) FROM (
                    SELECT DISTINCT i.map_provider, i.map_external_id, referenced AS line_external_id
                    FROM incidence i, unnest(i.line_external_ids) AS referenced
                ) r
                WHERE NOT EXISTS (
                    SELECT 1 FROM transport_map m JOIN line l ON l.map_id = m.id
                    WHERE m.provider = r.map_provider
                      AND m.external_id = r.map_external_id
                      AND l.external_id = r.line_external_id
                )
                """).getSingleResult();

        assertThat(missing.longValue()).isZero();
    }

    @Test
    void shouldLoadLiveIncidencesThatAreStillRunningWhenTheApplicationStarts() {
        Number running = (Number) entityManager.createNativeQuery("""
                SELECT count(*) FROM incidence
                WHERE id::text LIKE '99999999-%'
                  AND timestamp <= (now() AT TIME ZONE 'UTC')
                  AND timestamp + (GREATEST(duration, 21600000000000) / 1000) * interval '1 microsecond'
                      > (now() AT TIME ZONE 'UTC')
                """).getSingleResult();

        assertThat(running.longValue()).isEqualTo(6);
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
