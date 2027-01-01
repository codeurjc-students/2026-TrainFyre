package es.codeurjc.students.trainfyre.statistics.infrastructure.out;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.PostgresTestConfiguration;
import es.codeurjc.students.trainfyre.statistics.domain.TrackedLine;
import es.codeurjc.students.trainfyre.statistics.domain.TrackedMap;
import es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql.TrackedMapJPARepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({
        TrackedMapJPARepository.class,
        PostgresTestConfiguration.class
})
class TrackedMapPersistenceIntegrationTest {

    private static final UUID MAP_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID OTHER_MAP_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");
    private static final ZoneId CANARIAS = ZoneId.of("Atlantic/Canary");

    @Autowired
    private TrackedMapJPARepository adapter;

    @Autowired
    private EntityManager entityManager;

    @ParameterizedTest(name = "{0}")
    @MethodSource("maps")
    void shouldPersistAndReloadAMap(String name, TrackedMap original) {
        adapter.save(original);
        flushAndClear();

        assertThat(adapter.findById(original.mapId())).contains(original);
    }

    static Stream<Arguments> maps() {
        TrackedMap withLines = TrackedMap.of(MAP_ID, new DataSource("renfe", "madrid"), MADRID, List.of(new TrackedLine(1L, "C1", "C1"), new TrackedLine(2L, "C2", "Ramal")));
        return Stream.of(
                Arguments.of("a map with lines", withLines),
                Arguments.of("a map without lines", TrackedMap.of(MAP_ID, new DataSource("renfe", "madrid"), CANARIAS, List.of())),
                Arguments.of("a removed map", withLines.removed()));
    }

    @Test
    void shouldUseTheExternalIdAsTheCodeOfALineThatWasStoredWithoutOne() {
        adapter.save(TrackedMap.of(MAP_ID, new DataSource("renfe", "madrid"), MADRID, List.of(new TrackedLine(1L, "C1", "Ramal"))));
        flushAndClear();
        entityManager.createNativeQuery("UPDATE tracked_map SET lines = '[{\"lineId\": 1, \"externalId\": \"C1\"}]'").executeUpdate();

        assertThat(adapter.findById(MAP_ID)).get().extracting(TrackedMap::lines)
                .isEqualTo(List.of(new TrackedLine(1L, "C1", "C1")));
    }

    @Test
    void shouldReplaceTheStoredMapWhenSavingOneWithTheSameId() {
        adapter.save(TrackedMap.of(MAP_ID, new DataSource("renfe", "madrid"), MADRID, List.of(new TrackedLine(1L, "C1", "C1"))));
        flushAndClear();
        TrackedMap changed = TrackedMap.of(MAP_ID, new DataSource("renfe", "madrid"), CANARIAS, List.of(new TrackedLine(2L, "C2", "C2")));

        adapter.save(changed);
        flushAndClear();

        assertThat(adapter.findById(MAP_ID)).contains(changed);
    }

    @Test
    void shouldFindNothingWhenNoMapHasTheId() {
        assertThat(adapter.findById(MAP_ID)).isEmpty();
    }

    @Test
    void shouldFindTheActiveMapOfASource() {
        TrackedMap map = TrackedMap.of(MAP_ID, new DataSource("renfe", "madrid"), MADRID, List.of(new TrackedLine(1L, "C1", "C1")));
        adapter.save(map);
        adapter.save(TrackedMap.of(OTHER_MAP_ID, new DataSource("renfe", "barcelona"), MADRID, List.of()));
        flushAndClear();

        assertThat(adapter.findActiveBySource(new DataSource("renfe", "madrid"))).contains(map);
    }

    @Test
    void shouldNotFindARemovedMapBySourceButFindTheNewOneWithTheSameSource() {
        TrackedMap old = TrackedMap.of(MAP_ID, new DataSource("renfe", "madrid"), MADRID, List.of(new TrackedLine(1L, "C1", "C1")));
        TrackedMap recreated = TrackedMap.of(OTHER_MAP_ID, new DataSource("renfe", "madrid"), MADRID, List.of(new TrackedLine(5L, "C1", "C1")));
        adapter.save(old.removed());
        flushAndClear();

        assertThat(adapter.findActiveBySource(new DataSource("renfe", "madrid"))).isEmpty();

        adapter.save(recreated);
        flushAndClear();

        assertThat(adapter.findActiveBySource(new DataSource("renfe", "madrid"))).contains(recreated);
    }

    @Test
    void shouldFindOnlyTheActiveMaps() {
        TrackedMap active = TrackedMap.of(MAP_ID, new DataSource("renfe", "madrid"), MADRID, List.of(new TrackedLine(1L, "C1", "C1")));
        adapter.save(active);
        adapter.save(TrackedMap.of(OTHER_MAP_ID, new DataSource("metro", "madrid"), MADRID, List.of()).removed());
        flushAndClear();

        assertThat(adapter.findAllActive()).containsExactly(active);
    }

    @Test
    void shouldReturnAnEmptyListWhenThereAreNoActiveMaps() {
        assertThat(adapter.findAllActive()).isEmpty();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("nullArguments")
    void shouldThrowNullPointerExceptionWhenAnArgumentIsNull(String name, Consumer<TrackedMapJPARepository> call) {
        assertThatThrownBy(() -> call.accept(adapter)).isInstanceOf(NullPointerException.class);
    }

    static Stream<Arguments> nullArguments() {
        return Stream.of(
                Arguments.of("save null", (Consumer<TrackedMapJPARepository>) repository -> repository.save(null)),
                Arguments.of("findById null", (Consumer<TrackedMapJPARepository>) repository -> repository.findById(null)),
                Arguments.of("source without provider", (Consumer<TrackedMapJPARepository>) repository -> repository.findActiveBySource(new DataSource(null, "madrid"))),
                Arguments.of("source without external id", (Consumer<TrackedMapJPARepository>) repository -> repository.findActiveBySource(new DataSource("renfe", null))));
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
