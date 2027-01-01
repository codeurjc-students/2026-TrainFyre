package es.codeurjc.students.trainfyre.network.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.PostgresTestConfiguration;
import es.codeurjc.students.trainfyre.network.domain.DataSource;
import es.codeurjc.students.trainfyre.network.domain.GeoPoint;
import es.codeurjc.students.trainfyre.network.domain.Line;
import es.codeurjc.students.trainfyre.network.domain.LineColors;
import es.codeurjc.students.trainfyre.network.domain.LineData;
import es.codeurjc.students.trainfyre.network.domain.LineName;
import es.codeurjc.students.trainfyre.network.domain.LineStops;
import es.codeurjc.students.trainfyre.network.domain.LineType;
import es.codeurjc.students.trainfyre.network.domain.MapId;
import es.codeurjc.students.trainfyre.network.domain.MapMetadata;
import es.codeurjc.students.trainfyre.network.domain.Stop;
import es.codeurjc.students.trainfyre.network.domain.StopSequence;
import es.codeurjc.students.trainfyre.network.domain.TransportMap;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({TransportMapJPARepository.class, StopJPARepository.class, PostgresTestConfiguration.class})
class StopPersistenceIntegrationTest {

    private static final Stop ATOCHA = new Stop("par_4_1", "est_90_21", "Atocha", new GeoPoint(40.40651, -3.68952));
    private static final Stop SOL = new Stop("par_4_2", null, "Sol", new GeoPoint(40.41688, -3.70322));

    @Autowired
    private TransportMapJPARepository maps;

    @Autowired
    private StopJPARepository stops;

    @Autowired
    private EntityManager entityManager;

    private MapId savedMap(String externalId, Line... lines) {
        TransportMap map = TransportMap.createTransportMap(
                new MapMetadata(new DataSource("metro-madrid", externalId), "Metro de Madrid", ZoneId.of("Europe/Madrid"), "ES", null),
                List.of(lines), Instant.parse("2026-12-30T10:00:00Z"));
        maps.save(map);
        entityManager.clear();
        return map.getId();
    }

    private void replaceAllOf(MapId mapId, Stop... given) {
        stops.replaceAllOf(mapId, List.of(given));
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void shouldKeepTheStopsOfEachMap() {
        MapId madrid = savedMap("madrid");
        MapId other = savedMap("other");

        replaceAllOf(madrid, ATOCHA, SOL);
        replaceAllOf(other, ATOCHA);

        assertThat(stops.findAllOf(madrid)).containsExactlyInAnyOrder(ATOCHA, SOL);
        assertThat(stops.findAllOf(other)).containsExactly(ATOCHA);
        assertThat(stops.findAllOf(MapId.generate())).isEmpty();
    }

    @Test
    void shouldReplaceTheStopsOfOnlyThatMap() {
        MapId madrid = savedMap("madrid");
        MapId other = savedMap("other");
        replaceAllOf(madrid, ATOCHA, SOL);
        replaceAllOf(other, ATOCHA, SOL);
        Stop renamed = new Stop("par_4_1", null, "Estación del Arte", ATOCHA.location());

        replaceAllOf(madrid, renamed);

        assertThat(stops.findAllOf(madrid)).containsExactly(renamed);
        assertThat(stops.findAllOf(other)).containsExactlyInAnyOrder(ATOCHA, SOL);
    }

    @Test
    void shouldDeleteTheStopsWithTheirMap() {
        MapId madrid = savedMap("madrid");
        MapId other = savedMap("other");
        replaceAllOf(madrid, ATOCHA, SOL);
        replaceAllOf(other, SOL);

        maps.delete(madrid.value());

        assertThat(stops.findAllOf(madrid)).isEmpty();
        assertThat(stops.findAllOf(other)).containsExactly(SOL);
    }

    @Test
    void shouldKeepWhereEachLineStops() {
        LineStops lineStops = new LineStops(
                List.of(new StopSequence("Pinar de Chamartín", List.of("A", "B", "A")), new StopSequence(null, List.of("B", "A"))),
                List.of("A", "B", "C"));
        MapId madrid = savedMap("madrid",
                Line.createLine("L1", new LineData(new LineName("L1", null), LineType.METRO, LineColors.defaultFor("L1"), null, lineStops)),
                Line.createLine("L3", new LineName("L3", null), LineType.METRO, null));

        TransportMap stored = maps.findById(madrid.value(), TransportMap.class);

        assertThat(stored.findLine("L1").getStops()).isEqualTo(lineStops);
        assertThat(stored.findLine("L3").getStops()).isNull();
    }
}
