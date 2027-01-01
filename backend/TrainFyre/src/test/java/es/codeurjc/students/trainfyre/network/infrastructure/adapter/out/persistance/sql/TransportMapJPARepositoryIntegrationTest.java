package es.codeurjc.students.trainfyre.network.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.PostgresTestConfiguration;
import es.codeurjc.students.trainfyre.common.Pageable;
import es.codeurjc.students.trainfyre.common.SliceResponse;
import es.codeurjc.students.trainfyre.network.domain.ConcurrentMapUpdateException;
import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.network.domain.GeoPoint;
import es.codeurjc.students.trainfyre.network.domain.HexColor;
import es.codeurjc.students.trainfyre.network.domain.Line;
import es.codeurjc.students.trainfyre.network.domain.LineData;
import es.codeurjc.students.trainfyre.network.domain.LineColors;
import es.codeurjc.students.trainfyre.network.domain.LineChanges;
import es.codeurjc.students.trainfyre.network.domain.LineGeometry;
import es.codeurjc.students.trainfyre.network.domain.LineId;
import es.codeurjc.students.trainfyre.network.domain.LineName;
import es.codeurjc.students.trainfyre.network.domain.LinePath;
import es.codeurjc.students.trainfyre.network.domain.LineRef;
import es.codeurjc.students.trainfyre.network.domain.MapAlreadyExistsException;
import es.codeurjc.students.trainfyre.network.domain.MapNotFoundException;
import es.codeurjc.students.trainfyre.network.domain.LineType;
import es.codeurjc.students.trainfyre.network.domain.MapBounds;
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
import org.springframework.context.annotation.Import;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.net.URI;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({
        TransportMapJPARepository.class,
        PostgresTestConfiguration.class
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
    private static final int SLICE_SIZE = 10;
    private static final List<String> SORTED_NAMES = List.of("alpha", "bravo", "charlie", "delta", "echo");
    private static final List<String> UNORDERED_NAMES = List.of("charlie", "alpha", "echo", "bravo", "delta");
    private static final Instant LATER =LAST_UPDATED_AT.plusSeconds(3600);
    private static final DataSource OTHER_SOURCE = new DataSource("metro", "metro-madrid");
    private static final MapMetadata OTHER_METADATA =
            new MapMetadata(OTHER_SOURCE, "Metro Madrid", TIMEZONE, null, null);
    private static final MapBounds BOUNDS = new MapBounds(new GeoPoint(40.2, -3.9), new GeoPoint(40.6, -3.5));
    private static final LineGeometry GEOMETRY = new LineGeometry(List.of(
            new LinePath(List.of(new GeoPoint(40.41677512345678, -3.70379), new GeoPoint(40.4065, -3.6892), new GeoPoint(40.3924, -3.6585))),
            new LinePath(List.of(new GeoPoint(40.3924, -3.6585), new GeoPoint(40.38, -3.62)))));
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

    @Autowired
    private PlatformTransactionManager transactionManager;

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

    @Test
    void shouldThrowNullPointerExceptionWhenTheMapToSaveIsNull() {
        assertThatThrownBy(() -> adapter.save(null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldPersistIdMetadataAndLastUpdateWhenTheMapIsNew() {
        TransportMap map = TransportMap.createTransportMap(FULL_METADATA, LAST_UPDATED_AT);

        TransportMap saved = saveAndReload(map);

        assertThat(saved.getId()).isEqualTo(map.getId());
        assertThat(saved.getMapMetadata()).isEqualTo(FULL_METADATA);
        assertThat(saved.getLastUpdatedAt()).isEqualTo(LAST_UPDATED_AT);
    }

    @Test
    void shouldPersistTheLinesWithGeneratedIdsWhenTheMapIsNew() {
        TransportMap saved = saveAndReload(newMapWithTwoLines());

        assertThat(saved.lines()).extracting(Line::getExternalId, Line::getName, Line::getType, Line::getColors)
                .containsExactlyInAnyOrder(
                        tuple("C1", FIRST_LINE_NAME, LineType.RAIL, FIRST_LINE_COLORS),
                        tuple("C2", SECOND_LINE_NAME, LineType.BUS, SECOND_LINE_COLORS));
        assertThat(saved.lines()).extracting(Line::getId).doesNotContainNull().doesNotHaveDuplicates();
    }

    @Test
    void shouldAssignAVersionWhenTheMapIsNew() {
        assertThat(saveAndReload(TransportMap.createTransportMap(METADATA, LAST_UPDATED_AT)).getVersion()).isNotNull();
    }

    @Test
    void shouldReplaceTheWholeMetadataAndLastUpdateWhenAnExistingMapChanges() {
        TransportMap existing = saveAndReload(TransportMap.createTransportMap(FULL_METADATA, LAST_UPDATED_AT));
        existing.updateMetadata(OTHER_METADATA, LATER);

        TransportMap updated = saveAndReload(existing);

        assertThat(updated.getId()).isEqualTo(existing.getId());
        assertThat(updated.getMapMetadata()).isEqualTo(OTHER_METADATA);
        assertThat(updated.getLastUpdatedAt()).isEqualTo(LATER);
        assertThat(adapter.findBySource(SOURCE)).isEmpty();
    }

    @Test
    void shouldInsertTheNewLineAndKeepTheIdsOfTheOthersWhenALineIsAdded() {
        TransportMap existing = saveAndReload(newMapWithTwoLines());
        LineId firstId = existing.findLine("C1").getId();
        LineId secondId = existing.findLine("C2").getId();
        existing.addLine(Line.createLine("C3", FIRST_LINE_NAME, LineType.TRAM, null), LATER);

        TransportMap updated = saveAndReload(existing);

        assertThat(updated.lines()).extracting(Line::getExternalId).containsExactlyInAnyOrder("C1", "C2", "C3");
        assertThat(updated.findLine("C1").getId()).isEqualTo(firstId);
        assertThat(updated.findLine("C2").getId()).isEqualTo(secondId);
    }

    @Test
    void shouldUpdateTheLineKeepingItsIdWhenALineChanges() {
        TransportMap existing = saveAndReload(newMapWithTwoLines());
        LineId firstId = existing.findLine("C1").getId();
        existing.updateLine(new LineRef.ByExternalId("C1"), new LineChanges(SECOND_LINE_NAME, LineType.METRO, SECOND_LINE_COLORS), LATER);

        TransportMap updated = saveAndReload(existing);

        Line line = updated.findLine("C1");
        assertThat(line.getId()).isEqualTo(firstId);
        assertThat(line.getName()).isEqualTo(SECOND_LINE_NAME);
        assertThat(line.getType()).isEqualTo(LineType.METRO);
        assertThat(line.getColors()).isEqualTo(SECOND_LINE_COLORS);
        assertThat(updated.findLine("C2").getName()).isEqualTo(SECOND_LINE_NAME);
    }

    @Test
    void shouldDeleteTheLineWhenALineIsRemoved() {
        TransportMap existing = saveAndReload(newMapWithTwoLines());
        existing.removeLine(new LineRef.ByExternalId("C1"), LATER);

        TransportMap updated = saveAndReload(existing);

        assertThat(updated.lines()).extracting(Line::getExternalId).containsExactly("C2");
        assertThat(countLines()).isEqualTo(1);
    }

    @Test
    void shouldNotChangeOtherMapsWhenAMapIsSaved() {
        persist(TransportMap.createTransportMap(OTHER_METADATA, List.of(
                Line.createLine("M1", FIRST_LINE_NAME, LineType.METRO, FIRST_LINE_COLORS)), LAST_UPDATED_AT));
        TransportMap existing = saveAndReload(newMapWithTwoLines());
        existing.removeLine(new LineRef.ByExternalId("C1"), LATER);

        saveAndReload(existing);

        TransportMap other = adapter.findBySource(OTHER_SOURCE).orElseThrow();
        assertThat(other.lines()).extracting(Line::getExternalId).containsExactly("M1");
        assertThat(other.getLastUpdatedAt()).isEqualTo(LAST_UPDATED_AT);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("modificationsOfAnExistingMap")
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void shouldIncreaseTheVersionWhenAnExistingMapIsSaved(String scenario, Consumer<TransportMap> modification) {
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);
        transaction.executeWithoutResult(status -> adapter.save(newMapWithTwoLines()));

        try {
            TransportMap existing = transaction.execute(status -> adapter.findBySource(SOURCE).orElseThrow());
            modification.accept(existing);
            transaction.executeWithoutResult(status -> adapter.save(existing));

            TransportMap updated = transaction.execute(status -> adapter.findBySource(SOURCE).orElseThrow());
            assertThat(updated.getVersion()).isGreaterThan(existing.getVersion());
        } finally {
            repository.deleteAll();
        }
    }

    @Test
    void shouldThrowMapAlreadyExistsExceptionWhenANewMapHasTheSourceOfAnotherMap() {
        persist(TransportMap.createTransportMap(METADATA, LAST_UPDATED_AT));
        TransportMap duplicated = TransportMap.createTransportMap(
                new MapMetadata(SOURCE, "Another name", TIMEZONE, null, null), LAST_UPDATED_AT);

        assertThatThrownBy(() -> adapter.save(duplicated)).isInstanceOf(MapAlreadyExistsException.class);
    }

    @Test
    void shouldThrowMapAlreadyExistsExceptionWhenAnExistingMapTakesTheSourceOfAnotherMap() {
        persist(TransportMap.createTransportMap(OTHER_METADATA, LAST_UPDATED_AT));
        TransportMap existing = saveAndReload(TransportMap.createTransportMap(METADATA, LAST_UPDATED_AT));
        existing.updateMetadata(new MapMetadata(OTHER_SOURCE, "Same source", TIMEZONE, null, null), LATER);

        assertThatThrownBy(() -> adapter.save(existing)).isInstanceOf(MapAlreadyExistsException.class);
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void shouldThrowConcurrentMapUpdateExceptionWhenTheMapWasSavedByAnotherTransaction() {
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);
        transaction.executeWithoutResult(status -> adapter.save(newMapWithTwoLines()));

        try {
            TransportMap first = transaction.execute(status -> adapter.findBySource(SOURCE).orElseThrow());
            TransportMap second = transaction.execute(status -> adapter.findBySource(SOURCE).orElseThrow());
            first.updateMetadata(FULL_METADATA, LATER);
            second.updateMetadata(OTHER_METADATA, LATER);
            transaction.executeWithoutResult(status -> adapter.save(first));

            assertThatThrownBy(() -> transaction.executeWithoutResult(status -> adapter.save(second)))
                    .isInstanceOf(ConcurrentMapUpdateException.class);
        } finally {
            repository.deleteAll();
        }
    }

    @Test
    void shouldReturnMapWithItsMetadataAndLastUpdateWhenIdMatches() {
        TransportMap saved = persist(TransportMap.createTransportMap(FULL_METADATA, LAST_UPDATED_AT));

        TransportMap found = adapter.findById(saved.getId().value(), TransportMap.class);

        assertThat(found.getId()).isEqualTo(saved.getId());
        assertThat(found.getMapMetadata()).isEqualTo(FULL_METADATA);
        assertThat(found.getLastUpdatedAt()).isEqualTo(LAST_UPDATED_AT);
    }

    @Test
    void shouldReturnMapWithItsLinesAndVersionWhenIdMatches() {
        TransportMap saved = persist(newMapWithTwoLines());

        TransportMap found = adapter.findById(saved.getId().value(), TransportMap.class);

        assertThat(found.lines()).extracting(Line::getExternalId, Line::getName, Line::getType, Line::getColors)
                .containsExactlyInAnyOrder(
                        tuple("C1", FIRST_LINE_NAME, LineType.RAIL, FIRST_LINE_COLORS),
                        tuple("C2", SECOND_LINE_NAME, LineType.BUS, SECOND_LINE_COLORS));
        assertThat(found.lines()).extracting(Line::getId).doesNotContainNull();
        assertThat(found.getVersion()).isNotNull();
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void shouldReturnMapWithItsLinesWhenTheCallerHasNoTransactionAndTheIdMatches() {
        TransportMap saved = persist(newMapWithTwoLines());

        try {
            TransportMap found = adapter.findById(saved.getId().value(), TransportMap.class);

            assertThat(found.lines()).extracting(Line::getExternalId).containsExactlyInAnyOrder("C1", "C2");
        } finally {
            repository.deleteAll();
        }
    }

    @Test
    void shouldReturnOnlyTheMapWithTheIdWhenThereAreOtherMaps() {
        persist(TransportMap.createTransportMap(METADATA, LAST_UPDATED_AT));
        TransportMap other = persist(TransportMap.createTransportMap(OTHER_METADATA, LAST_UPDATED_AT));

        assertThat(adapter.findById(other.getId().value(), TransportMap.class).getId()).isEqualTo(other.getId());
    }

    @Test
    void shouldThrowMapNotFoundExceptionWhenNoMapHasTheId() {
        persist(TransportMap.createTransportMap(METADATA, LAST_UPDATED_AT));
        UUID unknownId = UUID.randomUUID();

        assertThatThrownBy(() -> adapter.findById(unknownId, TransportMap.class))
                .isInstanceOf(MapNotFoundException.class);
    }

    @Test
    void shouldThrowMapNotFoundExceptionWhenTheMapWasDeleted() {
        TransportMap saved = persist(TransportMap.createTransportMap(METADATA, LAST_UPDATED_AT));
        deleteAndFlush(saved);

        assertThatThrownBy(() -> adapter.findById(saved.getId().value(), TransportMap.class))
                .isInstanceOf(MapNotFoundException.class);
    }

    @Test
    void shouldThrowNullPointerExceptionWhenThePageableIsNull() {
        assertThatThrownBy(() -> adapter.findSlice(null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldReturnEmptySliceWithoutNextWhenThereAreNoMaps() {
        SliceResponse<TransportMap> slice = adapter.findSlice(new Pageable(0, SLICE_SIZE));

        assertThat(slice.content()).isEmpty();
        assertThat(slice.page()).isZero();
        assertThat(slice.hasNext()).isFalse();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("slicesOfFiveMaps")
    void shouldReturnTheMapsOfThePageInNameOrderAndWhetherAnotherSliceFollows(String scenario,
                                                                              Pageable pageable,
                                                                              List<String> expectedNames,
                                                                              boolean expectedHasNext) {
        persistMapsNamed(UNORDERED_NAMES);

        SliceResponse<TransportMap> slice = adapter.findSlice(pageable);

        assertThat(slice.content()).extracting(map -> map.getMapMetadata().name())
                .containsExactlyElementsOf(expectedNames);
        assertThat(slice.page()).isEqualTo(pageable.page());
        assertThat(slice.hasNext()).isEqualTo(expectedHasNext);
    }

    @Test
    void shouldOrderMapsByNameIgnoringCase() {
        persistMapsNamed(List.of("charlie", "Bravo", "alpha", "Delta"));

        SliceResponse<TransportMap> slice = adapter.findSlice(new Pageable(0, SLICE_SIZE));

        assertThat(slice.content()).extracting(map -> map.getMapMetadata().name())
                .containsExactly("alpha", "Bravo", "charlie", "Delta");
    }

    @Test
    void shouldOrderMapsWithTheSameNameById() {
        List<TransportMap> maps = persistMapsNamed(List.of("same", "same", "same"));

        SliceResponse<TransportMap> slice = adapter.findSlice(new Pageable(0, SLICE_SIZE));

        assertThat(slice.content()).extracting(map -> map.getId().value().toString())
                .isSorted()
                .containsExactlyInAnyOrderElementsOf(maps.stream().map(map -> map.getId().value().toString()).toList());
    }

    @Test
    void shouldReturnEachMapWithItsOwnMetadataAndLines() {
        persist(TransportMap.createTransportMap(FULL_METADATA, List.of(
                Line.createLine("C1", FIRST_LINE_NAME, LineType.RAIL, FIRST_LINE_COLORS),
                Line.createLine("C2", SECOND_LINE_NAME, LineType.BUS, SECOND_LINE_COLORS)), LAST_UPDATED_AT));
        persist(TransportMap.createTransportMap(OTHER_METADATA, List.of(
                Line.createLine("M1", FIRST_LINE_NAME, LineType.METRO, FIRST_LINE_COLORS)), LATER));

        List<TransportMap> content = adapter.findSlice(new Pageable(0, SLICE_SIZE)).content();

        assertThat(content).extracting(TransportMap::getMapMetadata).containsExactly(FULL_METADATA, OTHER_METADATA);
        assertThat(content).extracting(TransportMap::getLastUpdatedAt).containsExactly(LAST_UPDATED_AT, LATER);
        assertThat(content.get(0).lines()).extracting(Line::getExternalId).containsExactlyInAnyOrder("C1", "C2");
        assertThat(content.get(1).lines()).extracting(Line::getExternalId).containsExactly("M1");
        assertThat(content).allSatisfy(map -> assertThat(map.getVersion()).isNotNull());
        assertThat(content).flatExtracting(TransportMap::lines).extracting(Line::getId).doesNotContainNull();
    }

    @Test
    void shouldReturnOnceAndInNameOrderOnlyTheMapsWithAnyOfTheLines() {
        TransportMap charlie = saveAndReload(mapWithTwoLinesNamed("charlie"));
        TransportMap alpha = saveAndReload(mapWithTwoLinesNamed("alpha"));
        saveAndReload(mapWithTwoLinesNamed("bravo"));
        Set<LineId> lines = Set.of(
                charlie.findLine("C1").getId(), charlie.findLine("C2").getId(), alpha.findLine("C1").getId());

        SliceResponse<TransportMap> first = adapter.findSliceWithAnyOf(lines, new Pageable(0, 1));
        SliceResponse<TransportMap> second = adapter.findSliceWithAnyOf(lines, new Pageable(1, 1));

        assertThat(first.content()).extracting(TransportMap::getId).containsExactly(alpha.getId());
        assertThat(first.hasNext()).isTrue();
        assertThat(second.content()).extracting(TransportMap::getId).containsExactly(charlie.getId());
        assertThat(second.hasNext()).isFalse();
    }

    @Test
    void shouldReturnNoMapsWhenNoMapHasTheLines() {
        saveAndReload(newMapWithTwoLines());

        assertThat(adapter.findSliceWithAnyOf(Set.of(new LineId(-1L)), new Pageable(0, SLICE_SIZE)).content()).isEmpty();
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void shouldReturnTheMapsWithTheirLinesWhenTheCallerHasNoTransactionAndAskedForASlice() {
        persist(newMapWithTwoLines());

        try {
            List<TransportMap> content = adapter.findSlice(new Pageable(0, SLICE_SIZE)).content();

            assertThat(content).hasSize(1);
            assertThat(content.get(0).lines()).extracting(Line::getExternalId).containsExactlyInAnyOrder("C1", "C2");
        } finally {
            repository.deleteAll();
        }
    }

    @Test
    void shouldThrowNullPointerExceptionWhenTheIdToFindIsNull() {
        assertThatThrownBy(() -> adapter.findById(null, TransportMap.class))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldThrowNullPointerExceptionWhenTheIdToDeleteIsNull() {
        assertThatThrownBy(() -> adapter.delete(null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldDeleteTheMapWhenItExists() {
        TransportMap map = persist(newMapWithTwoLines());

        deleteAndFlush(map);

        assertThat(adapter.findBySource(SOURCE)).isEmpty();
        assertThat(repository.existsById(map.getId().value())).isFalse();
    }

    @Test
    void shouldDeleteTheLinesOfTheMapWhenTheMapIsDeleted() {
        TransportMap map = persist(newMapWithTwoLines());

        deleteAndFlush(map);

        assertThat(countLines()).isZero();
    }

    @Test
    void shouldKeepOtherMapsAndTheirLinesWhenAMapIsDeleted() {
        TransportMap map = persist(newMapWithTwoLines());
        TransportMap other = persist(TransportMap.createTransportMap(OTHER_METADATA, List.of(
                Line.createLine("M1", FIRST_LINE_NAME, LineType.METRO, FIRST_LINE_COLORS)), LAST_UPDATED_AT));

        deleteAndFlush(map);

        assertThat(adapter.findBySource(OTHER_SOURCE)).map(TransportMap::getId).contains(other.getId());
        assertThat(adapter.findBySource(OTHER_SOURCE).orElseThrow().lines())
                .extracting(Line::getExternalId).containsExactly("M1");
        assertThat(countLines()).isEqualTo(1);
    }

    @Test
    void shouldDoNothingWhenTheMapToDeleteDoesNotExist() {
        TransportMap existing = persist(newMapWithTwoLines());

        assertThatCode(() -> adapter.delete(UUID.randomUUID())).doesNotThrowAnyException();

        assertThat(adapter.findBySource(SOURCE)).map(TransportMap::getId).contains(existing.getId());
        assertThat(countLines()).isEqualTo(2);
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void shouldDeleteTheMapWhateverItsVersionWhenAnotherTransactionModifiedItAfterItWasLoaded() {
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);
        TransactionTemplate otherTransaction = new TransactionTemplate(transactionManager);
        otherTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        transaction.executeWithoutResult(status -> adapter.save(newMapWithTwoLines()));

        try {
            TransportMap loaded = transaction.execute(status -> adapter.findBySource(SOURCE).orElseThrow());
            loaded.updateMetadata(FULL_METADATA, LATER);

            transaction.executeWithoutResult(status -> {
                repository.findById(loaded.getId().value()).orElseThrow();
                otherTransaction.executeWithoutResult(other -> adapter.save(loaded));

                adapter.delete(loaded.getId().value());
            });

            Optional<TransportMap> found = transaction.execute(status -> adapter.findBySource(SOURCE));
            assertThat(found).isEmpty();
            assertThat(repository.count()).isZero();
        } finally {
            repository.deleteAll();
        }
    }

    @Test
    void shouldAllowSavingAMapWithTheSameSourceWhenTheMapWasDeleted() {
        TransportMap map = persist(newMapWithTwoLines());
        deleteAndFlush(map);

        TransportMap recreated = saveAndReload(TransportMap.createTransportMap(METADATA, LATER));

        assertThat(recreated.getId()).isNotEqualTo(map.getId());
    }

    private static Stream<Arguments> slicesOfFiveMaps() {
        return Stream.of(
                Arguments.of("first page", new Pageable(0, 2), List.of("alpha", "bravo"), true),
                Arguments.of("middle page", new Pageable(1, 2), List.of("charlie", "delta"), true),
                Arguments.of("last page with fewer maps than the size", new Pageable(2, 2), List.of("echo"), false),
                Arguments.of("last page that is exactly full", new Pageable(0, 5), SORTED_NAMES, false),
                Arguments.of("size larger than the number of maps", new Pageable(0, 10), SORTED_NAMES, false),
                Arguments.of("page right after the last one", new Pageable(3, 2), List.of(), false),
                Arguments.of("page far beyond the last one", new Pageable(10, 2), List.of(), false));
    }

    private List<TransportMap> persistMapsNamed(List<String> names) {
        return names.stream()
                .map(name -> persist(TransportMap.createTransportMap(new MapMetadata(
                        new DataSource(PROVIDER, "id-" + UUID.randomUUID()), name, TIMEZONE, null, null), LAST_UPDATED_AT)))
                .toList();
    }

    @Test
    void shouldReturnTheBoundsOfTheMapWhenItHasThemAndNoneWhenItHasNot() {
        persist(TransportMap.createTransportMap(METADATA, BOUNDS, List.of(), LAST_UPDATED_AT));
        persist(TransportMap.createTransportMap(OTHER_METADATA, LAST_UPDATED_AT));

        assertThat(adapter.findBySource(SOURCE).orElseThrow().getMapBounds()).isEqualTo(BOUNDS);
        assertThat(adapter.findBySource(OTHER_SOURCE).orElseThrow().getMapBounds()).isNull();
    }

    @Test
    void shouldReturnTheGeometryOfALineWithItsPathsAndPointsInOrderAndWithoutLosingPrecision() {
        persist(TransportMap.createTransportMap(METADATA, List.of(
                Line.createLine("C1", new LineData(FIRST_LINE_NAME, LineType.RAIL, FIRST_LINE_COLORS, GEOMETRY, null)),
                Line.createLine("C2", SECOND_LINE_NAME, LineType.BUS, SECOND_LINE_COLORS)), LAST_UPDATED_AT));

        TransportMap found = adapter.findBySource(SOURCE).orElseThrow();

        assertThat(found.findLine("C1").getGeometry()).isEqualTo(GEOMETRY);
        assertThat(found.findLine("C2").getGeometry()).isNull();
    }

    @Test
    void shouldSaveTheNewBoundsOfAnExistingMap() {
        TransportMap existing = saveAndReload(TransportMap.createTransportMap(METADATA, LAST_UPDATED_AT));
        existing.updateBounds(BOUNDS, LATER);

        TransportMap updated = saveAndReload(existing);

        assertThat(updated.getMapBounds()).isEqualTo(BOUNDS);
        assertThat(updated.getLastUpdatedAt()).isEqualTo(LATER);
    }

    @Test
    void shouldSaveTheNewGeometryOfALineOfAnExistingMapKeepingItsId() {
        TransportMap existing = saveAndReload(newMapWithTwoLines());
        LineId firstId = existing.findLine("C1").getId();
        existing.updateLine(new LineRef.ByExternalId("C1"), new LineChanges(null, null, null, GEOMETRY), LATER);

        TransportMap updated = saveAndReload(existing);

        assertThat(updated.findLine("C1").getGeometry()).isEqualTo(GEOMETRY);
        assertThat(updated.findLine("C1").getId()).isEqualTo(firstId);
        assertThat(updated.findLine("C2").getGeometry()).isNull();
    }

    private static Stream<Arguments> modificationsOfAnExistingMap() {
        return Stream.of(
                Arguments.of("metadata change",
                        (Consumer<TransportMap>) map -> map.updateMetadata(FULL_METADATA, LATER)),
                Arguments.of("line change that does not touch lastUpdatedAt",
                        (Consumer<TransportMap>) map -> map.addLine(
                                Line.createLine("C3", FIRST_LINE_NAME, LineType.TRAM, null))));
    }

    private static TransportMap newMapWithTwoLines() {
        return mapWithTwoLines(METADATA);
    }

    private static TransportMap mapWithTwoLinesNamed(String name) {
        return mapWithTwoLines(new MapMetadata(new DataSource(PROVIDER, name), name, TIMEZONE, null, null));
    }

    private static TransportMap mapWithTwoLines(MapMetadata metadata) {
        return TransportMap.createTransportMap(metadata, List.of(
                Line.createLine("C1", FIRST_LINE_NAME, LineType.RAIL, FIRST_LINE_COLORS),
                Line.createLine("C2", SECOND_LINE_NAME, LineType.BUS, SECOND_LINE_COLORS)), LAST_UPDATED_AT);
    }

    private TransportMap saveAndReload(TransportMap map) {
        adapter.save(map);
        entityManager.flush();
        entityManager.clear();
        return adapter.findBySource(map.getMapMetadata().source()).orElseThrow();
    }

    private void deleteAndFlush(TransportMap map) {
        adapter.delete(map.getId().value());
        entityManager.flush();
        entityManager.clear();
    }

    private long countLines() {
        return entityManager.createQuery("select count(l) from LineEntity l", Long.class).getSingleResult();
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
}
