package es.codeurjc.students.trainfyre.statistics.infrastructure.in;

import es.codeurjc.students.trainfyre.statistics.application.port.in.GetDailyStatisticsUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.GetLineStatisticsUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.GetStatisticRangeUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.GetStatisticUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetDailyStatisticsQuery;
import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetLineStatisticsQuery;
import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetStatisticQuery;
import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetStatisticRangeQuery;
import es.codeurjc.students.trainfyre.statistics.domain.Granularity;
import es.codeurjc.students.trainfyre.statistics.domain.LineTarget;
import es.codeurjc.students.trainfyre.statistics.domain.MapTarget;
import es.codeurjc.students.trainfyre.statistics.domain.Statistic;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticRange;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticTarget;
import es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.StatisticController;
import es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.StatisticExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.statistics.IncidenceMetricsTestBuilder.anIncidenceMetrics;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class StatisticControllerTest {

    private static final String URL = "/api/v2/statistics";
    private static final String MAP_ID = "00000000-0000-0000-0000-000000000001";
    private static final LocalDate DAY = LocalDate.of(2026, 3, 18);

    @Mock
    private GetStatisticUseCase getStatisticUseCase;
    @Mock
    private GetLineStatisticsUseCase getLineStatisticsUseCase;
    @Mock
    private GetStatisticRangeUseCase getStatisticRangeUseCase;
    @Mock
    private GetDailyStatisticsUseCase getDailyStatisticsUseCase;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new StatisticController(
                        getStatisticUseCase, getLineStatisticsUseCase, getStatisticRangeUseCase, getDailyStatisticsUseCase))
                .setControllerAdvice(new StatisticExceptionHandler())
                .build();
    }

    @Test
    void shouldReturnTheStatisticOfAWholeMap() throws Exception {
        StatisticKey key = new StatisticKey(new MapTarget(UUID.fromString(MAP_ID)), Granularity.MONTH, DAY);
        when(getStatisticUseCase.execute(new GetStatisticQuery(key))).thenReturn(new Statistic(key, anIncidenceMetrics().build()));

        mockMvc.perform(get(URL).param("mapId", MAP_ID).param("granularity", "MONTH").param("date", "2026-03-18"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mapId").value(MAP_ID))
                .andExpect(jsonPath("$.lineId").isEmpty())
                .andExpect(jsonPath("$.granularity").value("MONTH"))
                .andExpect(jsonPath("$.periodStart").value("2026-03-01"))
                .andExpect(jsonPath("$.periodEnd").value("2026-03-31"))
                .andExpect(jsonPath("$.metrics.incidenceCount").value(5));
    }

    @Test
    void shouldReturnTheStatisticOfALineWhenTheLineIdIsGiven() throws Exception {
        StatisticKey key = new StatisticKey(new LineTarget(UUID.fromString(MAP_ID), 7L), Granularity.DAY, DAY);
        when(getStatisticUseCase.execute(new GetStatisticQuery(key))).thenReturn(new Statistic(key, anIncidenceMetrics().build()));

        mockMvc.perform(get(URL).param("mapId", MAP_ID).param("lineId", "7").param("granularity", "DAY").param("date", "2026-03-18"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lineId").value(7))
                .andExpect(jsonPath("$.periodStart").value("2026-03-18"));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("requestedKeys")
    void shouldAskForTheStatisticOfThePeriodContainingTheDate(String name, String granularity, String lineId, StatisticTarget target) throws Exception {
        StatisticKey key = new StatisticKey(target, Granularity.valueOf(granularity), DAY);
        when(getStatisticUseCase.execute(any())).thenReturn(new Statistic(key, anIncidenceMetrics().build()));

        var request = get(URL).param("mapId", MAP_ID).param("granularity", granularity).param("date", "2026-03-20");
        mockMvc.perform(lineId == null ? request : request.param("lineId", lineId)).andExpect(status().isOk());

        ArgumentCaptor<GetStatisticQuery> captor = ArgumentCaptor.forClass(GetStatisticQuery.class);
        verify(getStatisticUseCase).execute(captor.capture());
        assertThat(captor.getValue().key()).isEqualTo(new StatisticKey(target, Granularity.valueOf(granularity), LocalDate.of(2026, 3, 20)));
    }

    static Stream<Arguments> requestedKeys() {
        UUID mapId = UUID.fromString(MAP_ID);
        return Stream.of(
                Arguments.of("a week of a map", "WEEK", null, new MapTarget(mapId)),
                Arguments.of("a month of a map", "MONTH", null, new MapTarget(mapId)),
                Arguments.of("a year of a line", "YEAR", "3", new LineTarget(mapId, 3L)));
    }

    @Test
    void shouldAnswerNotFoundWhenThereIsNoStatisticForThePeriod() throws Exception {
        when(getStatisticUseCase.execute(any())).thenThrow(new NoSuchElementException("Statistic not found"));

        mockMvc.perform(get(URL).param("mapId", MAP_ID).param("granularity", "MONTH").param("date", "2026-03-18"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Statistic not found"));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidRequests")
    void shouldAnswerBadRequestWhenAParameterIsMissingOrInvalid(String name, String mapId, String lineId, String granularity, String date) throws Exception {
        var request = get(URL);
        if (mapId != null) request = request.param("mapId", mapId);
        if (lineId != null) request = request.param("lineId", lineId);
        if (granularity != null) request = request.param("granularity", granularity);
        if (date != null) request = request.param("date", date);

        mockMvc.perform(request).andExpect(status().isBadRequest());

        verifyNoInteractions(getStatisticUseCase);
    }

    static Stream<Arguments> invalidRequests() {
        return Stream.of(
                Arguments.of("no map id", null, null, "MONTH", "2026-03-18"),
                Arguments.of("no granularity", MAP_ID, null, null, "2026-03-18"),
                Arguments.of("no date", MAP_ID, null, "MONTH", null),
                Arguments.of("a map id that is not a UUID", "map-1", null, "MONTH", "2026-03-18"),
                Arguments.of("a line id that is not a number", MAP_ID, "line", "MONTH", "2026-03-18"),
                Arguments.of("an unknown granularity", MAP_ID, null, "DECADE", "2026-03-18"),
                Arguments.of("a date that is not ISO", MAP_ID, null, "MONTH", "18/03/2026"));
    }

    @Test
    void shouldReturnTheStatisticsOfTheLinesOfAMapForThePeriodContainingTheDate() throws Exception {
        UUID mapId = UUID.fromString(MAP_ID);
        StatisticKey first = new StatisticKey(new LineTarget(mapId, 1L), Granularity.MONTH, DAY);
        StatisticKey second = new StatisticKey(new LineTarget(mapId, 2L), Granularity.MONTH, DAY);
        when(getLineStatisticsUseCase.execute(new GetLineStatisticsQuery(mapId, Granularity.MONTH, LocalDate.of(2026, 3, 20))))
                .thenReturn(List.of(new Statistic(first, anIncidenceMetrics().build()), new Statistic(second, anIncidenceMetrics().build())));

        mockMvc.perform(get(URL + "/lines").param("mapId", MAP_ID).param("granularity", "MONTH").param("date", "2026-03-20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].lineId").value(1))
                .andExpect(jsonPath("$[1].lineId").value(2))
                .andExpect(jsonPath("$[0].periodStart").value("2026-03-01"))
                .andExpect(jsonPath("$[0].metrics.incidenceCount").value(5));
    }

    @Test
    void shouldReturnAnEmptyListWhenTheLinesHaveNoStatisticsForThePeriod() throws Exception {
        when(getLineStatisticsUseCase.execute(any(GetLineStatisticsQuery.class))).thenReturn(List.of());

        mockMvc.perform(get(URL + "/lines").param("mapId", MAP_ID).param("granularity", "YEAR").param("date", "2026-03-20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidLineRequests")
    void shouldAnswerBadRequestWhenAParameterOfTheLinesIsMissingOrInvalid(String name, String mapId, String granularity, String date) throws Exception {
        var request = get(URL + "/lines");
        if (mapId != null) request = request.param("mapId", mapId);
        if (granularity != null) request = request.param("granularity", granularity);
        if (date != null) request = request.param("date", date);

        mockMvc.perform(request).andExpect(status().isBadRequest());

        verifyNoInteractions(getLineStatisticsUseCase);
    }

    static Stream<Arguments> invalidLineRequests() {
        return Stream.of(
                Arguments.of("no map id", null, "MONTH", "2026-03-18"),
                Arguments.of("no granularity", MAP_ID, null, "2026-03-18"),
                Arguments.of("no date", MAP_ID, "MONTH", null),
                Arguments.of("a map id that is not a UUID", "map-1", "MONTH", "2026-03-18"),
                Arguments.of("an unknown granularity", MAP_ID, "DECADE", "2026-03-18"),
                Arguments.of("a date that is not ISO", MAP_ID, "MONTH", "18/03/2026"));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("requestedKeys")
    void shouldReturnTheStatisticOfEachDayOfThePeriodContainingTheDate(String name, String granularity, String lineId, StatisticTarget target) throws Exception {
        StatisticKey period = new StatisticKey(target, Granularity.valueOf(granularity), LocalDate.of(2026, 3, 20));
        when(getDailyStatisticsUseCase.execute(new GetDailyStatisticsQuery(period))).thenReturn(List.of(
                new Statistic(new StatisticKey(target, Granularity.DAY, DAY), anIncidenceMetrics().build()),
                new Statistic(new StatisticKey(target, Granularity.DAY, DAY.plusDays(1)), anIncidenceMetrics().build())));

        var request = get(URL + "/days").param("mapId", MAP_ID).param("granularity", granularity).param("date", "2026-03-20");
        mockMvc.perform(lineId == null ? request : request.param("lineId", lineId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].granularity").value("DAY"))
                .andExpect(jsonPath("$[0].periodStart").value("2026-03-18"))
                .andExpect(jsonPath("$[1].periodStart").value("2026-03-19"))
                .andExpect(jsonPath("$[0].metrics.incidenceCount").value(5));
    }

    @Test
    void shouldReturnTheFirstAndTheLastDayWithStatisticsOfAMap() throws Exception {
        when(getStatisticRangeUseCase.execute(new GetStatisticRangeQuery(UUID.fromString(MAP_ID))))
                .thenReturn(new StatisticRange(LocalDate.of(2026, 12, 16), LocalDate.of(2026, 12, 25)));

        mockMvc.perform(get(URL + "/range").param("mapId", MAP_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstDay").value("2026-12-16"))
                .andExpect(jsonPath("$.lastDay").value("2026-12-25"));
    }

    @Test
    void shouldAnswerNotFoundWhenTheMapHasNoStatisticsYet() throws Exception {
        when(getStatisticRangeUseCase.execute(any())).thenThrow(new NoSuchElementException("The map has no statistics yet"));

        mockMvc.perform(get(URL + "/range").param("mapId", MAP_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("The map has no statistics yet"));
    }

    @Test
    void shouldAnswerBadRequestWhenTheMapIdOfTheRangeIsMissingOrIsNotAUuid() throws Exception {
        mockMvc.perform(get(URL + "/range")).andExpect(status().isBadRequest());
        mockMvc.perform(get(URL + "/range").param("mapId", "map-1")).andExpect(status().isBadRequest());

        verifyNoInteractions(getStatisticRangeUseCase);
    }
}
