package es.codeurjc.students.trainfyre.network.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.network.domain.DataSource;
import es.codeurjc.students.trainfyre.network.domain.HexColor;
import es.codeurjc.students.trainfyre.network.domain.Line;
import es.codeurjc.students.trainfyre.network.domain.LineColors;
import es.codeurjc.students.trainfyre.network.domain.LineName;
import es.codeurjc.students.trainfyre.network.domain.LineType;
import es.codeurjc.students.trainfyre.network.domain.MapMetadata;
import es.codeurjc.students.trainfyre.network.domain.TransportMap;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.net.URI;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({
        TransportMapJPARepository.class,
        TransportMapJPARepositoryIntegrationTest.DatabaseConfiguration.class
})
class TransportMapJPARepositoryIntegrationTest {

    private static final String PROVIDER = "renfe";
    private static final String EXTERNAL_ID = "cercanias-madrid";
    private static final DataSource SOURCE = new DataSource(PROVIDER, EXTERNAL_ID);
    private static final ZoneId TIMEZONE = ZoneId.of("Europe/Madrid");
    private static final Instant LAST_UPDATED_AT = Instant.parse("2026-01-01T10:00:00Z");
    private static final MapMetadata METADATA = new MapMetadata(SOURCE, "Cercanias Madrid", TIMEZONE, null, null);
    private static final MapMetadata FULL_METADATA =
            new MapMetadata(SOURCE, "Cercanias Madrid", TIMEZONE, "ES", URI.create("https://www.renfe.com"));
    private static final LineName FIRST_LINE_NAME = new LineName("C1", "Cercanias C1");
    private static final LineName SECOND_LINE_NAME = new LineName("C2", "Cercanias C2");
    private static final LineColors FIRST_LINE_COLORS = new LineColors(new HexColor("FF0000"), new HexColor("FFFFFF"));
    private static final LineColors SECOND_LINE_COLORS = new LineColors(new HexColor("00FF00"), new HexColor("000000"));

    @Autowired
    private TransportMapJPARepository adapter;

    @Autowired
    private TransportMapRepository repository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldReturnMapWithItsMetadataAndLastUpdateWhenSourceMatches() {
        TransportMap saved = persist(TransportMap.createTransportMap(FULL_METADATA, LAST_UPDATED_AT));

        Optional<TransportMap> found = adapter.findBySource(SOURCE);

        assertThat(found).isPresent();
        assertThat(found.get().getId()).isEqualTo(saved.getId());
        assertThat(found.get().getMapMetadata()).isEqualTo(FULL_METADATA);
        assertThat(found.get().getLastUpdatedAt()).isEqualTo(LAST_UPDATED_AT);
    }

    @Test
    void shouldReturnMapWithItsLinesWhenSourceMatches() {
        persist(TransportMap.createTransportMap(METADATA, List.of(
                Line.createLine("C1", FIRST_LINE_NAME, LineType.RAIL, FIRST_LINE_COLORS),
                Line.createLine("C2", SECOND_LINE_NAME, LineType.BUS, SECOND_LINE_COLORS)), LAST_UPDATED_AT));

        TransportMap found = adapter.findBySource(SOURCE).orElseThrow();

        assertThat(found.lines()).extracting(Line::getExternalId, Line::getName, Line::getType, Line::getColors)
                .containsExactlyInAnyOrder(
                        tuple("C1", FIRST_LINE_NAME, LineType.RAIL, FIRST_LINE_COLORS),
                        tuple("C2", SECOND_LINE_NAME, LineType.BUS, SECOND_LINE_COLORS));
    }

    @Test
    void shouldReturnLinesWithTheIdsAssignedByThePersistenceWhenSourceMatches() {
        persist(TransportMap.createTransportMap(METADATA, List.of(
                Line.createLine("C1", FIRST_LINE_NAME, LineType.RAIL, FIRST_LINE_COLORS),
                Line.createLine("C2", SECOND_LINE_NAME, LineType.BUS, SECOND_LINE_COLORS)), LAST_UPDATED_AT));

        TransportMap found = adapter.findBySource(SOURCE).orElseThrow();

        assertThat(found.lines()).hasSize(2).allSatisfy(line -> assertThat(line.getId()).isNotNull());
        assertThat(found.lines()).containsExactlyInAnyOrderElementsOf(found.linesByExternalId());
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void shouldReturnMapWithItsLinesWhenTheCallerHasNoTransaction() {
        persist(TransportMap.createTransportMap(METADATA, List.of(
                Line.createLine("C1", FIRST_LINE_NAME, LineType.RAIL, FIRST_LINE_COLORS)), LAST_UPDATED_AT));

        try {
            TransportMap found = adapter.findBySource(SOURCE).orElseThrow();

            assertThat(found.lines()).extracting(Line::getExternalId).containsExactly("C1");
        } finally {
            repository.deleteAll();
        }
    }

    @Test
    void shouldReturnMapWithoutLinesAndWithoutOptionalMetadataWhenTheMapHasNone() {
        persist(TransportMap.createTransportMap(METADATA, LAST_UPDATED_AT));

        TransportMap found = adapter.findBySource(SOURCE).orElseThrow();

        assertThat(found.getMapMetadata()).isEqualTo(METADATA);
        assertThat(found.lines()).isEmpty();
        assertThat(found.linesByExternalId()).isEmpty();
    }

    @Test
    void shouldReturnMapWithTheVersionAssignedByThePersistenceWhenSourceMatches() {
        persist(TransportMap.createTransportMap(METADATA, LAST_UPDATED_AT));

        assertThat(adapter.findBySource(SOURCE).orElseThrow().getVersion()).isNotNull();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("sourcesThatDoNotMatch")
    void shouldReturnEmptyWhenNoMapHasTheSource(String scenario, DataSource source) {
        persist(TransportMap.createTransportMap(METADATA, LAST_UPDATED_AT));

        assertThat(adapter.findBySource(source)).isEmpty();
    }

    @Test
    void shouldReturnEmptyWhenThereAreNoMaps() {
        assertThat(adapter.findBySource(SOURCE)).isEmpty();
    }

    @Test
    void shouldMatchTheProviderIgnoringCaseWhenTheSourceUsesUppercase() {
        TransportMap saved = persist(TransportMap.createTransportMap(METADATA, LAST_UPDATED_AT));

        Optional<TransportMap> found = adapter.findBySource(new DataSource("RENFE", EXTERNAL_ID));

        assertThat(found).map(TransportMap::getId).contains(saved.getId());
    }

    @Test
    void shouldReturnOnlyTheMapOfTheSourceWhenOtherProvidersShareTheExternalId() {
        DataSource otherSource = new DataSource("metro", EXTERNAL_ID);
        persist(TransportMap.createTransportMap(METADATA, LAST_UPDATED_AT));
        TransportMap otherMap = persist(TransportMap.createTransportMap(
                new MapMetadata(otherSource, "Metro Madrid", TIMEZONE, null, null), LAST_UPDATED_AT));

        Optional<TransportMap> found = adapter.findBySource(otherSource);

        assertThat(found).map(TransportMap::getId).contains(otherMap.getId());
    }

    @Test
    void shouldReturnOnlyTheMapOfTheSourceWhenTheProviderHasOtherMaps() {
        TransportMap map = persist(TransportMap.createTransportMap(METADATA, LAST_UPDATED_AT));
        persist(TransportMap.createTransportMap(
                new MapMetadata(new DataSource(PROVIDER, "cercanias-valencia"), "Cercanias Valencia", TIMEZONE, null, null),
                LAST_UPDATED_AT));

        Optional<TransportMap> found = adapter.findBySource(SOURCE);

        assertThat(found).map(TransportMap::getId).contains(map.getId());
    }

    @Test
    void shouldThrowNullPointerExceptionWhenSourceIsNull() {
        assertThatThrownBy(() -> adapter.findBySource(null)).isInstanceOf(NullPointerException.class);
    }

    private static Stream<Arguments> sourcesThatDoNotMatch() {
        return Stream.of(
                Arguments.of("other provider", new DataSource("metro", EXTERNAL_ID)),
                Arguments.of("other external id", new DataSource(PROVIDER, "cercanias-valencia")),
                Arguments.of("other provider and external id", new DataSource("metro", "metro-madrid")),
                Arguments.of("external id with other case", new DataSource(PROVIDER, EXTERNAL_ID.toUpperCase())));
    }

    private TransportMap persist(TransportMap map) {
        repository.saveAndFlush(new TransportMapEntity(map));
        entityManager.clear();
        return map;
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
