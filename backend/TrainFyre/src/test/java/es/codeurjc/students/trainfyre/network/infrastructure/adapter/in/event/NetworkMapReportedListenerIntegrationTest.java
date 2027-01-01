package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.event;

import es.codeurjc.students.trainfyre.PostgresTestConfiguration;
import es.codeurjc.students.trainfyre.common.UpsertResult;
import es.codeurjc.students.trainfyre.ingest.domain.LineColors;
import es.codeurjc.students.trainfyre.ingest.domain.LineName;
import es.codeurjc.students.trainfyre.ingest.domain.MapDescription;
import es.codeurjc.students.trainfyre.ingest.domain.NetworkMapReported;
import es.codeurjc.students.trainfyre.ingest.domain.ReportedLine;
import es.codeurjc.students.trainfyre.ingest.domain.TransportMode;
import es.codeurjc.students.trainfyre.network.application.port.in.UpsertTransportMapUseCase;
import es.codeurjc.students.trainfyre.network.application.port.in.command.UpsertTransportMapCommand;
import es.codeurjc.students.trainfyre.network.application.service.MapChangeAnnouncer;
import es.codeurjc.students.trainfyre.network.application.service.UpsertTransportMapService;
import es.codeurjc.students.trainfyre.network.domain.DataSource;
import es.codeurjc.students.trainfyre.network.domain.GeoPoint;
import es.codeurjc.students.trainfyre.network.domain.HexColor;
import es.codeurjc.students.trainfyre.network.domain.Line;
import es.codeurjc.students.trainfyre.network.domain.LineData;
import es.codeurjc.students.trainfyre.network.domain.LineStops;
import es.codeurjc.students.trainfyre.network.domain.LineType;
import es.codeurjc.students.trainfyre.network.domain.MapMetadata;
import es.codeurjc.students.trainfyre.network.domain.Stop;
import es.codeurjc.students.trainfyre.network.domain.StopSequence;
import es.codeurjc.students.trainfyre.network.domain.TransportMap;
import es.codeurjc.students.trainfyre.network.infrastructure.adapter.out.event.SpringMapChangePublisher;
import es.codeurjc.students.trainfyre.network.infrastructure.adapter.out.persistance.sql.StopJPARepository;
import es.codeurjc.students.trainfyre.network.infrastructure.adapter.out.persistance.sql.TransportMapJPARepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

import java.net.URI;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static es.codeurjc.students.trainfyre.ingest.NetworkMapReportedTestBuilder.aLineWithStops;
import static es.codeurjc.students.trainfyre.ingest.NetworkMapReportedTestBuilder.aNetworkMapReported;
import static es.codeurjc.students.trainfyre.ingest.NetworkMapReportedTestBuilder.aStop;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Publishes a reported map with a real Spring event mechanism and a real database that already holds the map it
 * reports on, created by the test itself and not by the development seed, and checks what the network module stores: the whole flow from the event to the tables.
 */
@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({
        TransportMapJPARepository.class,
        StopJPARepository.class,
        UpsertTransportMapService.class,
        MapChangeAnnouncer.class,
        SpringMapChangePublisher.class,
        NetworkMapReportedListener.class,
        PostgresTestConfiguration.class, NetworkMapReportedListenerIntegrationTest.DatabaseConfiguration.class
})
class NetworkMapReportedListenerIntegrationTest {

    private static final Instant NOW = Instant.parse("2026-12-10T10:00:00Z");
    private static final DataSource EMT = new DataSource("emt-madrid", "madrid");
    private static final LineColors BLUE = new LineColors("0178BC", "FFFFFF");

    @Autowired
    private ApplicationEventPublisher events;
    @Autowired
    private TransportMapJPARepository repository;
    @Autowired
    private StopJPARepository stops;
    @Autowired
    private UpsertTransportMapUseCase upsertTransportMapUseCase;
    @Autowired
    private EntityManager entityManager;

    @BeforeEach
    void storeTheMapThatTheReportsUpdate() {
        repository.save(TransportMap.createTransportMap(
                new MapMetadata(EMT, "EMT Madrid", ZoneId.of("Europe/Madrid"), "ES", URI.create("https://www.emtmadrid.es")),
                List.of(storedLine("005", "Central - Airport"), storedLine("027", "Embajadores"), storedLine("501", "Night")),
                NOW.minusSeconds(3600)));
    }

    private static Line storedLine(String externalId, String longName) {
        return Line.createLine(externalId,
                new es.codeurjc.students.trainfyre.network.domain.LineName(externalId, longName), LineType.BUS,
                new es.codeurjc.students.trainfyre.network.domain.LineColors(new HexColor("0178BC"), new HexColor("FFFFFF")));
    }

    private TransportMap stored(DataSource source) {
        entityManager.flush();
        entityManager.clear();
        return repository.findBySource(source).orElseThrow();
    }

    private static ReportedLine line(String externalId, String shortName, String longName) {
        return new ReportedLine(externalId, new LineName(shortName, longName), TransportMode.BUS, BLUE);
    }

    private static NetworkMapReported emtReport(String name, List<ReportedLine> lines) {
        return new NetworkMapReported("emt-madrid", "madrid",
                new MapDescription(name, ZoneId.of("Europe/Madrid"), "ES", URI.create("https://www.emtmadrid.es")), lines);
    }

    @Test
    void shouldUpdateTheExistingMapKeepingTheIdsOfItsLinesAndAddingTheNewOnesWithoutDeletingTheRest() {
        TransportMap before = stored(EMT);
        Long idOf027 = before.findLine("027").getId().value();
        int linesBefore = before.linesByExternalId().size();

        events.publishEvent(emtReport("EMT Madrid bus", List.of(line("027", "27", "Embajadores - Castilla"), line("999", "999", "New line"))));

        TransportMap after = stored(EMT);
        assertThat(after.getId()).isEqualTo(before.getId());
        assertThat(after.getMapMetadata().name()).isEqualTo("EMT Madrid bus");
        assertThat(after.getLastUpdatedAt()).isEqualTo(NOW);
        assertThat(after.findLine("027").getId().value()).isEqualTo(idOf027);
        assertThat(after.findLine("027").getName().longName()).isEqualTo("Embajadores - Castilla");
        assertThat(after.findLine("999").getId()).isNotNull();
        assertThat(after.linesByExternalId()).hasSize(linesBefore + 1);
    }

    @Test
    void shouldLeaveTheMapAsItIsWhenTheSameReportArrivesAgain() {
        NetworkMapReported report = emtReport("EMT Madrid bus", List.of(line("027", "27", "Embajadores - Castilla")));
        events.publishEvent(report);
        TransportMap first = stored(EMT);

        events.publishEvent(report);
        TransportMap second = stored(EMT);

        assertThat(second.getVersion()).isEqualTo(first.getVersion());
        assertThat(second.getLastUpdatedAt()).isEqualTo(first.getLastUpdatedAt());
        assertThat(second.linesByExternalId()).hasSameSizeAs(first.linesByExternalId());
    }

    @Test
    void shouldCreateTheMapWithItsLinesWhenNoMapHasTheSource() {
        List<ReportedLine> lines = new ArrayList<>(List.of(line("L1", "1", "One"), line("L2", "2", "Two")));

        events.publishEvent(new NetworkMapReported("new-provider", "city",
                new MapDescription("New city", ZoneId.of("Europe/Paris"), "FR", null), lines));

        TransportMap created = stored(new DataSource("new-provider", "city"));
        assertThat(created.getMapMetadata().name()).isEqualTo("New city");
        assertThat(created.getLastUpdatedAt()).isEqualTo(NOW);
        assertThat(created.linesByExternalId()).extracting(Line::getExternalId).containsExactlyInAnyOrder("L1", "L2");
        assertThat(created.linesByExternalId()).allSatisfy(line -> assertThat(line.getId()).isNotNull());
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class DatabaseConfiguration {

        @Bean
        Clock clock() {
            return Clock.fixed(NOW, ZoneOffset.UTC);
        }
    }

    @Test
    void shouldStoreTheStopsOfTheReportedLinesAndKeepThemWhenTheNextReportHasNone() {
        NetworkMapReported withStops = aNetworkMapReported().withLines(List.of(aLineWithStops("A", "B"))).withStops(aStop("A"), aStop("B")).build();

        events.publishEvent(withStops);
        events.publishEvent(aNetworkMapReported().withLines(List.of(line("027", "27", "Embajadores - Castilla"))).build());

        TransportMap map = stored(EMT);
        assertThat(map.findLine("027").getStops().stopExternalIds()).containsExactly("A", "B");
        assertThat(stops.findAllOf(map.getId())).extracting(Stop::name).containsExactlyInAnyOrder("Stop A", "Stop B");
    }

    @Test
    void shouldFindTheSameStopsWhenTheyAreReportedAgain() {
        LineStops lineStops = new LineStops(List.of(new StopSequence(null, List.of("A", "B", "A"))), List.of("A", "B"));
        UpsertTransportMapCommand report = new UpsertTransportMapCommand(
                stored(EMT).getMapMetadata(), null,
                List.of(Line.createLine("C9", new LineData(
                        new es.codeurjc.students.trainfyre.network.domain.LineName("C9", null), LineType.RAIL,
                        es.codeurjc.students.trainfyre.network.domain.LineColors.defaultFor("C9"), null, lineStops))),
                List.of(new Stop("A", "S1", "Cercedilla", new GeoPoint(40.7376129, -4.0662985)), new Stop("B", null, "Los Cotos", new GeoPoint(40.8223419, -3.9644961))),
                NOW);

        assertThat(upsertTransportMapUseCase.execute(report)).isEqualTo(UpsertResult.UPDATED);
        entityManager.flush();
        entityManager.clear();
        assertThat(upsertTransportMapUseCase.execute(report)).isEqualTo(UpsertResult.UNCHANGED);
    }
}
