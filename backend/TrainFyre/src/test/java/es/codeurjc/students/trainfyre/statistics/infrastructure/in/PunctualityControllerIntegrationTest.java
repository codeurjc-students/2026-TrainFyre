package es.codeurjc.students.trainfyre.statistics.infrastructure.in;

import es.codeurjc.students.trainfyre.security.infrastructure.adapter.in.jwt.AuthenticatedUserJwtConverter;
import es.codeurjc.students.trainfyre.security.infrastructure.config.JwtConfiguration;
import es.codeurjc.students.trainfyre.security.infrastructure.config.SecurityConfiguration;
import es.codeurjc.students.trainfyre.statistics.application.port.in.GetLinePunctualityUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.GetPunctualityUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetLinePunctualityQuery;
import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetPunctualityQuery;
import es.codeurjc.students.trainfyre.statistics.domain.Granularity;
import es.codeurjc.students.trainfyre.statistics.domain.LineTarget;
import es.codeurjc.students.trainfyre.statistics.domain.MapTarget;
import es.codeurjc.students.trainfyre.statistics.domain.PunctualityReport;
import es.codeurjc.students.trainfyre.statistics.domain.FinalDelay;
import es.codeurjc.students.trainfyre.statistics.domain.ServedTrip;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;
import es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.PunctualityController;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

import static es.codeurjc.students.trainfyre.statistics.LineServiceDayTestBuilder.MONDAY;
import static es.codeurjc.students.trainfyre.statistics.LineServiceDayTestBuilder.aLineServiceDay;
import static es.codeurjc.students.trainfyre.statistics.LineServiceDayTestBuilder.aTrip;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PunctualityController.class)
@Import({SecurityConfiguration.class, JwtConfiguration.class, AuthenticatedUserJwtConverter.class})
class PunctualityControllerIntegrationTest {

    private static final String URL = "/api/v2/statistics/punctuality";
    private static final UUID MAP_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final String ON_MONDAY = "?mapId=" + MAP_ID + "&granularity=DAY&date=2026-12-28";
    private static final Instant NOW = Instant.parse("2026-12-31T10:00:00Z");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GetPunctualityUseCase getPunctualityUseCase;

    @MockitoBean
    private GetLinePunctualityUseCase getLinePunctualityUseCase;

    @MockitoBean
    private Clock clock;

    @BeforeEach
    void setUp() {
        when(clock.instant()).thenReturn(NOW);
    }

    private static ServedTrip late(String departure, int minutes) {
        Instant start = Instant.parse(departure);
        return ServedTrip.of("T" + minutes, start, start.plusSeconds(1800), false, 0, new FinalDelay(Duration.ofMinutes(minutes), false));
    }

    private static PunctualityReport reportOf(StatisticKey key, ServedTrip... trips) {
        return PunctualityReport.of(key, List.of(aLineServiceDay().withTrips(trips).build()), ZoneId.of("Europe/Madrid"));
    }

    @Test
    void shouldAnswerToAnyoneHowTheTrainsOfAMapArrive() throws Exception {
        StatisticKey key = new StatisticKey(new MapTarget(MAP_ID), Granularity.DAY, MONDAY);
        when(getPunctualityUseCase.execute(new GetPunctualityQuery(key, NOW))).thenReturn(reportOf(key,
                late("2026-12-28T07:00:00Z", 1), late("2026-12-28T07:20:00Z", 4), late("2026-12-28T07:40:00Z", 9), aTrip("T", "2026-12-28T13:00:00Z")));

        mockMvc.perform(get(URL + ON_MONDAY)).andExpect(status().isOk()).andExpect(content().json("""
                {
                  "mapId": "00000000-0000-0000-0000-000000000001", "lineId": null, "granularity": "DAY",
                  "periodStart": "2026-12-28", "periodEnd": "2026-12-28",
                  "whole": {
                    "trips": 4, "known": 3, "onTime": 2, "cancelled": 0, "onTimePercentage": 66, "meanLateness": "PT9M",
                    "delays": {"UP_TO_3": 1, "UP_TO_5": 1, "UP_TO_10": 1, "UP_TO_15": 0, "OVER_15": 0},
                    "affected": {"CRITICAL": 0, "HIGH": 0, "MODERATE": 0, "LOW": 0, "INFORMATIONAL": 0},
                    "servicePercentage": 100, "reliability": 83
                  },
                  "byDayPart": {
                    "EARLY_MORNING": {"trips": 0, "known": 0, "onTime": 0, "onTimePercentage": null, "servicePercentage": null},
                    "MORNING": {"trips": 3, "known": 3, "onTime": 2, "onTimePercentage": 66},
                    "AFTERNOON": {"trips": 1, "known": 0, "onTime": 0, "onTimePercentage": null, "meanLateness": null, "reliability": null},
                    "NIGHT": {"trips": 0}
                  }
                }""", JsonCompareMode.LENIENT));
    }

    @Test
    void shouldAnswerToAnyoneHowTheTrainsOfALineArrive() throws Exception {
        StatisticKey key = new StatisticKey(new LineTarget(MAP_ID, 5L), Granularity.DAY, MONDAY);
        when(getPunctualityUseCase.execute(new GetPunctualityQuery(key, NOW))).thenReturn(reportOf(key));

        mockMvc.perform(get(URL + ON_MONDAY + "&lineId=5")).andExpect(status().isOk())
                .andExpect(jsonPath("$.lineId").value(5))
                .andExpect(jsonPath("$.whole.trips").value(0));
    }

    @Test
    void shouldAnswerToAnyoneHowTheTrainsOfEachLineArrive() throws Exception {
        StatisticKey key = new StatisticKey(new LineTarget(MAP_ID, 5L), Granularity.DAY, MONDAY);
        when(getLinePunctualityUseCase.execute(new GetLinePunctualityQuery(MAP_ID, Granularity.DAY, MONDAY, NOW))).thenReturn(List.of(reportOf(key)));

        mockMvc.perform(get(URL + "/lines" + ON_MONDAY)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].lineId").value(5));
    }

    @Test
    void shouldAnswerNotFoundWhenThereIsNoSuchMap() throws Exception {
        when(getPunctualityUseCase.execute(any())).thenThrow(new NoSuchElementException("No active tracked map"));

        mockMvc.perform(get(URL + ON_MONDAY)).andExpect(status().isNotFound()).andExpect(jsonPath("$.detail").value("No active tracked map"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"?granularity=DAY&date=2026-12-28", "?mapId=1&granularity=DAY&date=2026-12-28", "/lines?granularity=DAY&date=2026-12-28"})
    void shouldRejectARequestWithoutAValidMap(String request) throws Exception {
        mockMvc.perform(get(URL + request)).andExpect(status().isBadRequest());

        verifyNoInteractions(getPunctualityUseCase, getLinePunctualityUseCase);
    }
}
