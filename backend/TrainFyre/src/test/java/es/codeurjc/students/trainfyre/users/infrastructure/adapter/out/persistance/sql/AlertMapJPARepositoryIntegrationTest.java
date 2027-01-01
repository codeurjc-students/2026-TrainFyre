package es.codeurjc.students.trainfyre.users.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.PostgresTestConfiguration;
import es.codeurjc.students.trainfyre.users.domain.AlertLine;
import es.codeurjc.students.trainfyre.users.domain.AlertMap;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({AlertMapJPARepository.class, PostgresTestConfiguration.class})
class AlertMapJPARepositoryIntegrationTest {

    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");

    @Autowired
    private AlertMapJPARepository adapter;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldKeepAMapAndFindItByItsSource() {
        AlertMap map = map(UUID.randomUUID(), "Cercanías Madrid", List.of(new AlertLine(1L, "C1", "C1"),
                new AlertLine(2L, "C2", "Ramal")));

        adapter.save(map);
        flushAndClear();

        assertThat(adapter.findBySource(map.source())).contains(map);
        assertThat(adapter.findBySource(new DataSource("adif", map.source().externalId()))).isEmpty();
    }

    @Test
    void shouldReplaceTheCopyWhenTheMapIsSynchronizedAgain() {
        UUID mapId = UUID.randomUUID();
        adapter.save(map(mapId, "Old name", List.of(new AlertLine(1L, "C1", "C1"))));
        flushAndClear();

        AlertMap changed = map(mapId, "New name", List.of(new AlertLine(3L, "C3", "C3")));
        adapter.save(changed);
        flushAndClear();

        assertThat(adapter.findBySource(changed.source())).contains(changed);
    }

    @Test
    void shouldForgetADeletedMapAndIgnoreAnUnknownOne() {
        AlertMap map = map(UUID.randomUUID(), "Cercanías Madrid", List.of(new AlertLine(1L, "C1", "C1")));
        adapter.save(map);
        flushAndClear();

        adapter.deleteById(map.mapId());
        adapter.deleteById(UUID.randomUUID());
        flushAndClear();

        assertThat(adapter.findBySource(map.source())).isEmpty();
    }

    private static AlertMap map(UUID mapId, String name, List<AlertLine> lines) {
        return new AlertMap(mapId, new DataSource("renfe", "madrid-" + mapId), name, MADRID, lines);
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
