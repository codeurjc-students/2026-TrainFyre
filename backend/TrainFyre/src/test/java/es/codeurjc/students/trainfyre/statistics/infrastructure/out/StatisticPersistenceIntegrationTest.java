package es.codeurjc.students.trainfyre.statistics.infrastructure.out;

import es.codeurjc.students.trainfyre.PostgresTestConfiguration;
import es.codeurjc.students.trainfyre.statistics.domain.Granularity;
import es.codeurjc.students.trainfyre.statistics.domain.LineTarget;
import es.codeurjc.students.trainfyre.statistics.domain.MapTarget;
import es.codeurjc.students.trainfyre.statistics.domain.Statistic;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticAlreadyExistsException;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticRange;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticTarget;
import es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql.StatisticJPARepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.statistics.IncidenceMetricsTestBuilder.anIncidenceMetrics;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({
        StatisticJPARepository.class,
        PostgresTestConfiguration.class
})
class StatisticPersistenceIntegrationTest {

    private static final UUID MAP_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID OTHER_MAP_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final StatisticTarget MAP = new MapTarget(MAP_ID);
    private static final StatisticTarget LINE = new LineTarget(MAP_ID, 7L);
    private static final LocalDate MARCH_FIRST = LocalDate.of(2026, 3, 1);
    private static final LocalDate MARCH_LAST = LocalDate.of(2026, 3, 31);

    @Autowired
    private StatisticJPARepository adapter;

    @Autowired
    private EntityManager entityManager;

    @ParameterizedTest(name = "{0}")
    @MethodSource("statistics")
    void shouldPersistAndReloadAStatistic(String name, Statistic original) {
        adapter.save(original);
        flushAndClear();

        Statistic reloaded = adapter.findById(original.key(), Statistic.class);

        assertThat(reloaded).isEqualTo(original);
    }

    static Stream<Arguments> statistics() {
        return Stream.of(
                Arguments.of("a whole map in a day", day(MAP, MARCH_FIRST)),
                Arguments.of("a line in a day", day(LINE, MARCH_FIRST)),
                Arguments.of("the line with id 0", day(new LineTarget(MAP_ID, 0L), MARCH_FIRST)),
                Arguments.of("a map in a year", new Statistic(
                        new StatisticKey(MAP, Granularity.YEAR, MARCH_FIRST), anIncidenceMetrics().build())));
    }

    @Test
    void shouldKeepTheLineWithIdZeroApartFromTheWholeMap() {
        Statistic wholeMap = day(MAP, MARCH_FIRST);
        Statistic lineZero = day(new LineTarget(MAP_ID, 0L), MARCH_FIRST);

        adapter.save(wholeMap);
        adapter.save(lineZero);
        flushAndClear();

        assertThat(adapter.findById(wholeMap.key(), Statistic.class).key().target()).isEqualTo(MAP);
        assertThat(adapter.findById(lineZero.key(), Statistic.class).key().target()).isEqualTo(new LineTarget(MAP_ID, 0L));
    }

    @Test
    void shouldThrowNoSuchElementExceptionWhenThereIsNoStatisticWithTheKey() {
        StatisticKey missing = new StatisticKey(MAP, Granularity.DAY, MARCH_FIRST);

        assertThatThrownBy(() -> adapter.findById(missing, Statistic.class)).isInstanceOf(NoSuchElementException.class);
    }

    @Test
    void shouldThrowStatisticAlreadyExistsExceptionWhenTheKeyIsAlreadyStored() {
        adapter.save(day(MAP, MARCH_FIRST));
        flushAndClear();

        assertThatThrownBy(() -> adapter.save(day(MAP, MARCH_FIRST))).isInstanceOf(StatisticAlreadyExistsException.class);
    }

    @Test
    void shouldFindTheStatisticsOfTheLinesOfTheMapForThePeriodWithoutTheRest() {
        LineTarget secondLine = new LineTarget(MAP_ID, 8L);
        Statistic first = day(LINE, MARCH_FIRST);
        Statistic second = day(secondLine, MARCH_FIRST);
        adapter.save(first);
        adapter.save(second);
        adapter.save(day(MAP, MARCH_FIRST));
        adapter.save(day(LINE, MARCH_FIRST.plusDays(1)));
        adapter.save(day(new LineTarget(OTHER_MAP_ID, 7L), MARCH_FIRST));
        adapter.save(new Statistic(new StatisticKey(LINE, Granularity.MONTH, MARCH_FIRST), anIncidenceMetrics().build()));
        flushAndClear();

        List<Statistic> found = adapter.findAllLinesOfMap(MAP_ID, Granularity.DAY, MARCH_FIRST);

        assertThat(found).containsExactlyInAnyOrder(first, second);
    }

    @Test
    void shouldFindTheLinesOfThePeriodGivenAnyDayOfIt() {
        Statistic month = new Statistic(new StatisticKey(LINE, Granularity.MONTH, MARCH_FIRST), anIncidenceMetrics().build());
        adapter.save(month);
        flushAndClear();

        assertThat(adapter.findAllLinesOfMap(MAP_ID, Granularity.MONTH, MARCH_LAST)).containsExactly(month);
    }

    @Test
    void shouldFindWhatOfTheMapHasAnyStatisticBetweenTwoDaysBothIncluded() {
        adapter.save(day(MAP, MARCH_FIRST));
        adapter.save(day(MAP, MARCH_FIRST.plusDays(1)));
        adapter.save(day(LINE, MARCH_LAST));
        adapter.save(day(new LineTarget(MAP_ID, 8L), MARCH_LAST.plusDays(1)));
        adapter.save(day(new LineTarget(OTHER_MAP_ID, 9L), MARCH_FIRST));
        adapter.save(new Statistic(new StatisticKey(new LineTarget(MAP_ID, 10L), Granularity.MONTH, MARCH_FIRST), anIncidenceMetrics().build()));
        flushAndClear();

        assertThat(adapter.findTargetsBetween(MAP_ID, Granularity.DAY, MARCH_FIRST, MARCH_LAST)).containsExactlyInAnyOrder(MAP, LINE);
    }

    static Stream<Executable> searchesOfTargetsWithANull() {
        StatisticJPARepository port = new StatisticJPARepository(null);
        return Stream.of(
                () -> port.findTargetsBetween(null, Granularity.DAY, MARCH_FIRST, MARCH_LAST),
                () -> port.findTargetsBetween(MAP_ID, null, MARCH_FIRST, MARCH_LAST),
                () -> port.findTargetsBetween(MAP_ID, Granularity.DAY, null, MARCH_LAST),
                () -> port.findTargetsBetween(MAP_ID, Granularity.DAY, MARCH_FIRST, null));
    }

    @ParameterizedTest
    @MethodSource("searchesOfTargetsWithANull")
    void shouldNeedEveryArgumentToFindWhatHasStatistics(Executable search) {
        assertThatThrownBy(search::execute).isInstanceOf(NullPointerException.class).hasMessageContaining("should not be null");
    }

    @Test
    void shouldFindNoLinesWhenTheMapHasNoStatisticsForThePeriod() {
        assertThat(adapter.findAllLinesOfMap(MAP_ID, Granularity.DAY, MARCH_FIRST)).isEmpty();
    }

    @Test
    void shouldThrowNullPointerExceptionWhenLookingForTheLinesOfAMapWithANullArgument() {
        assertThatThrownBy(() -> adapter.findAllLinesOfMap(null, Granularity.DAY, MARCH_FIRST)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> adapter.findAllLinesOfMap(MAP_ID, null, MARCH_FIRST)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> adapter.findAllLinesOfMap(MAP_ID, Granularity.DAY, null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldKnowWhetherAStatisticWithTheKeyIsStored() {
        adapter.save(day(MAP, MARCH_FIRST));
        flushAndClear();

        assertThat(adapter.existsByKey(new StatisticKey(MAP, Granularity.DAY, MARCH_FIRST))).isTrue();
        assertThat(adapter.existsByKey(new StatisticKey(MAP, Granularity.DAY, MARCH_FIRST.plusDays(1)))).isFalse();
        assertThat(adapter.existsByKey(new StatisticKey(LINE, Granularity.DAY, MARCH_FIRST))).isFalse();
        assertThat(adapter.existsByKey(new StatisticKey(MAP, Granularity.MONTH, MARCH_FIRST))).isFalse();
    }

    @Test
    void shouldThrowNullPointerExceptionWhenAskingWhetherANullKeyIsStored() {
        assertThatThrownBy(() -> adapter.existsByKey(null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldFindTheStatisticsOfTheTargetAndGranularityWhoseDayIsInTheRangeBothIncluded() {
        Statistic first = day(MAP, MARCH_FIRST);
        Statistic middle = day(MAP, MARCH_FIRST.plusDays(14));
        Statistic last = day(MAP, MARCH_LAST);
        adapter.save(first);
        adapter.save(middle);
        adapter.save(last);
        flushAndClear();

        List<Statistic> found = adapter.findAllByTargetAndGranularityBetween(MAP, Granularity.DAY, MARCH_FIRST, MARCH_LAST);

        assertThat(found).containsExactlyInAnyOrder(first, middle, last);
    }

    @Test
    void shouldLeaveOutWhatIsOutsideTheTargetTheGranularityOrTheRange() {
        Statistic inside = day(MAP, MARCH_FIRST);
        adapter.save(inside);
        adapter.save(day(MAP, MARCH_FIRST.minusDays(1)));
        adapter.save(day(MAP, MARCH_LAST.plusDays(1)));
        adapter.save(day(LINE, MARCH_FIRST));
        adapter.save(day(new MapTarget(OTHER_MAP_ID), MARCH_FIRST));
        adapter.save(new Statistic(new StatisticKey(MAP, Granularity.MONTH, MARCH_FIRST), anIncidenceMetrics().build()));
        flushAndClear();

        List<Statistic> found = adapter.findAllByTargetAndGranularityBetween(MAP, Granularity.DAY, MARCH_FIRST, MARCH_LAST);

        assertThat(found).containsExactly(inside);
    }

    @Test
    void shouldFindTheStatisticsOfALineOfTheMapWithoutThoseOfTheWholeMap() {
        Statistic line = day(LINE, MARCH_FIRST);
        adapter.save(line);
        adapter.save(day(MAP, MARCH_FIRST));
        adapter.save(day(new LineTarget(MAP_ID, 8L), MARCH_FIRST));
        flushAndClear();

        List<Statistic> found = adapter.findAllByTargetAndGranularityBetween(LINE, Granularity.DAY, MARCH_FIRST, MARCH_LAST);

        assertThat(found).containsExactly(line);
    }

    @Test
    void shouldReturnAnEmptyListWhenThereAreNoStatisticsInTheRange() {
        assertThat(adapter.findAllByTargetAndGranularityBetween(MAP, Granularity.DAY, MARCH_FIRST, MARCH_LAST)).isEmpty();
    }

    @Test
    void shouldFindTheFirstAndTheLastDayWithAStatisticOfTheMapWithoutTheRest() {
        adapter.save(day(MAP, MARCH_FIRST.plusDays(3)));
        adapter.save(day(MAP, MARCH_FIRST.plusDays(9)));
        adapter.save(day(MAP, MARCH_FIRST.plusDays(5)));
        adapter.save(day(LINE, MARCH_FIRST));
        adapter.save(day(new MapTarget(OTHER_MAP_ID), MARCH_LAST));
        adapter.save(new Statistic(new StatisticKey(MAP, Granularity.MONTH, MARCH_FIRST), anIncidenceMetrics().build()));
        flushAndClear();

        assertThat(adapter.findDaysOfMap(MAP_ID)).contains(new StatisticRange(MARCH_FIRST.plusDays(3), MARCH_FIRST.plusDays(9)));
    }

    @Test
    void shouldFindNoDaysWhenTheMapHasNoStatisticOfAnyDay() {
        adapter.save(day(new MapTarget(OTHER_MAP_ID), MARCH_FIRST));
        flushAndClear();

        assertThat(adapter.findDaysOfMap(MAP_ID)).isEmpty();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("nullArguments")
    void shouldThrowNullPointerExceptionWhenAnArgumentIsNull(String name, Consumer<StatisticJPARepository> call) {
        assertThatThrownBy(() -> call.accept(adapter)).isInstanceOf(NullPointerException.class);
    }

    static Stream<Arguments> nullArguments() {
        return Stream.of(
                Arguments.of("save null", (Consumer<StatisticJPARepository>) repository -> repository.save(null)),
                Arguments.of("findById null", (Consumer<StatisticJPARepository>) repository -> repository.findById(null, Statistic.class)),
                Arguments.of("findDaysOfMap null", (Consumer<StatisticJPARepository>) repository -> repository.findDaysOfMap(null)),
                Arguments.of("range without target", (Consumer<StatisticJPARepository>) repository ->
                        repository.findAllByTargetAndGranularityBetween(null, Granularity.DAY, MARCH_FIRST, MARCH_LAST)),
                Arguments.of("range without granularity", (Consumer<StatisticJPARepository>) repository ->
                        repository.findAllByTargetAndGranularityBetween(MAP, null, MARCH_FIRST, MARCH_LAST)),
                Arguments.of("range without start", (Consumer<StatisticJPARepository>) repository ->
                        repository.findAllByTargetAndGranularityBetween(MAP, Granularity.DAY, null, MARCH_LAST)),
                Arguments.of("range without end", (Consumer<StatisticJPARepository>) repository ->
                        repository.findAllByTargetAndGranularityBetween(MAP, Granularity.DAY, MARCH_FIRST, null)));
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    private static Statistic day(StatisticTarget target, LocalDate day) {
        return new Statistic(new StatisticKey(target, Granularity.DAY, day), anIncidenceMetrics().build());
    }
}
