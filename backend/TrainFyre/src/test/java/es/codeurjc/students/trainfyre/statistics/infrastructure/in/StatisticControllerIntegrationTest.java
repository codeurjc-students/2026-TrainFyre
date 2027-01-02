package es.codeurjc.students.trainfyre.statistics.infrastructure.in;

import es.codeurjc.students.trainfyre.statistics.application.port.out.StatisticPort;
import es.codeurjc.students.trainfyre.statistics.domain.Granularity;
import es.codeurjc.students.trainfyre.statistics.domain.LineTarget;
import es.codeurjc.students.trainfyre.statistics.domain.MapTarget;
import es.codeurjc.students.trainfyre.statistics.domain.Statistic;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticRange;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

import static es.codeurjc.students.trainfyre.statistics.IncidenceMetricsTestBuilder.anIncidenceMetrics;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class StatisticControllerIntegrationTest {

    private static final String URL = "/api/v2/statistics";
    private static final UUID MAP_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private StatisticPort statisticPort;

    @Test
    void shouldReadAStatisticWithoutLoggingInThroughTheRealServiceAndSecurity() throws Exception {
        StatisticKey key = new StatisticKey(new MapTarget(MAP_ID), Granularity.MONTH, LocalDate.of(2026, 3, 1));
        when(statisticPort.findById(eq(key), eq(Statistic.class))).thenReturn(new Statistic(key, anIncidenceMetrics().build()));

        mockMvc.perform(get(URL).param("mapId", MAP_ID.toString()).param("granularity", "MONTH").param("date", "2026-03-18"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mapId").value(MAP_ID.toString()))
                .andExpect(jsonPath("$.periodStart").value("2026-03-01"))
                .andExpect(jsonPath("$.metrics.incidenceCount").value(5));
    }

    @Test
    void shouldReadTheStatisticsOfTheLinesOfAMapWithoutLoggingIn() throws Exception {
        StatisticKey key = new StatisticKey(new LineTarget(MAP_ID, 7L), Granularity.MONTH, LocalDate.of(2026, 3, 1));
        when(statisticPort.findAllLinesOfMap(MAP_ID, Granularity.MONTH, LocalDate.of(2026, 3, 18)))
                .thenReturn(List.of(new Statistic(key, anIncidenceMetrics().build())));

        mockMvc.perform(get(URL + "/lines").param("mapId", MAP_ID.toString()).param("granularity", "MONTH").param("date", "2026-03-18"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].lineId").value(7))
                .andExpect(jsonPath("$[0].metrics.incidenceCount").value(5));
    }

    @Test
    void shouldReadEachDayOfAPeriodWithoutLoggingIn() throws Exception {
        StatisticKey key = new StatisticKey(new MapTarget(MAP_ID), Granularity.DAY, LocalDate.of(2026, 3, 18));
        when(statisticPort.findAllByTargetAndGranularityBetween(
                new MapTarget(MAP_ID), Granularity.DAY, LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 31)))
                .thenReturn(List.of(new Statistic(key, anIncidenceMetrics().build())));

        mockMvc.perform(get(URL + "/days").param("mapId", MAP_ID.toString()).param("granularity", "MONTH").param("date", "2026-03-18"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].periodStart").value("2026-03-18"))
                .andExpect(jsonPath("$[0].metrics.incidenceCount").value(5));
    }

    @Test
    void shouldReadTheDaysWithStatisticsOfAMapWithoutLoggingIn() throws Exception {
        when(statisticPort.findDaysOfMap(MAP_ID))
                .thenReturn(Optional.of(new StatisticRange(LocalDate.of(2026, 12, 16), LocalDate.of(2026, 12, 25))));

        mockMvc.perform(get(URL + "/range").param("mapId", MAP_ID.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstDay").value("2026-12-16"))
                .andExpect(jsonPath("$.lastDay").value("2026-12-25"));
    }

    @Test
    void shouldAnswerNotFoundWhenThereIsNoStatistic() throws Exception {
        when(statisticPort.findById(any(), eq(Statistic.class))).thenThrow(new NoSuchElementException("Statistic not found"));

        mockMvc.perform(get(URL).param("mapId", MAP_ID.toString()).param("granularity", "MONTH").param("date", "2026-03-18"))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldNotAllowWritingStatisticsThroughTheApi() throws Exception {
        mockMvc.perform(post(URL)).andExpect(status().isUnauthorized());
    }
}
