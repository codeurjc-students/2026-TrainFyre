package es.codeurjc.students.trainfyre.trips.infrastructure.adapter.in.web;

import es.codeurjc.students.trainfyre.common.domain.LineSource;
import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.security.infrastructure.adapter.in.jwt.AuthenticatedUserJwtConverter;
import es.codeurjc.students.trainfyre.security.infrastructure.config.JwtConfiguration;
import es.codeurjc.students.trainfyre.security.infrastructure.config.SecurityConfiguration;
import es.codeurjc.students.trainfyre.trips.application.port.in.GetDeparturesUseCase;
import es.codeurjc.students.trainfyre.trips.application.port.in.query.GetDeparturesQuery;
import es.codeurjc.students.trainfyre.trips.domain.Departure;
import es.codeurjc.students.trainfyre.trips.domain.DepartureStatus;
import es.codeurjc.students.trainfyre.trips.domain.TripId;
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
import java.time.Instant;
import java.util.List;

import static es.codeurjc.students.trainfyre.trips.TripTestBuilder.MONDAY;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DepartureController.class)
@Import({SecurityConfiguration.class, JwtConfiguration.class, AuthenticatedUserJwtConverter.class})
class DepartureControllerIntegrationTest {

    private static final String OF_THE_C5 = "/api/v2/trips/departures?provider=renfe&mapExternalId=10&lineExternalId=C5&stopExternalId=35012";
    private static final Instant NOW = Instant.parse("2026-12-28T07:30:20Z");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GetDeparturesUseCase getDeparturesUseCase;

    @MockitoBean
    private Clock clock;

    @BeforeEach
    void setUp() {
        when(clock.instant()).thenReturn(NOW);
    }

    private void givenDepartures(Departure... departures) {
        when(getDeparturesUseCase.execute(new GetDeparturesQuery(new LineSource(new DataSource("renfe", "10"), "C5"), "35012", NOW))).thenReturn(List.of(departures));
    }

    @Test
    void shouldAnswerToAnyoneWhenEachTripLeavesTheStop() throws Exception {
        givenDepartures(new Departure(new TripId(new DataSource("renfe", "10"), "T1", MONDAY), List.of("35001", "35012", "35002"), 1,
                Instant.parse("2026-12-28T07:40:00Z"), Instant.parse("2026-12-28T07:43:10Z"), DepartureStatus.EXPECTED));

        mockMvc.perform(get(OF_THE_C5)).andExpect(status().isOk()).andExpect(content().json("""
                [{
                  "tripExternalId": "T1", "stopExternalIds": ["35001", "35012", "35002"], "stop": 1,
                  "plannedAt": "2026-12-28T07:40:00Z", "expectedAt": "2026-12-28T07:43:10Z", "status": "EXPECTED"
                }]""", JsonCompareMode.STRICT));
    }

    @Test
    void shouldAnswerAnEmptyListWhenNothingIsKnownToLeave() throws Exception {
        givenDepartures();

        mockMvc.perform(get(OF_THE_C5)).andExpect(status().isOk()).andExpect(content().json("[]", JsonCompareMode.STRICT));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "mapExternalId=10&lineExternalId=C5&stopExternalId=35012", "provider=renfe&lineExternalId=C5&stopExternalId=35012",
            "provider=renfe&mapExternalId=10&stopExternalId=35012", "provider=renfe&mapExternalId=10&lineExternalId=C5",
            "provider=&mapExternalId=10&lineExternalId=C5&stopExternalId=35012", "provider=renfe&mapExternalId=&lineExternalId=C5&stopExternalId=35012",
            "provider=renfe&mapExternalId=10&lineExternalId=&stopExternalId=35012"})
    void shouldRejectARequestWithoutTheLineOrTheStop(String parameters) throws Exception {
        mockMvc.perform(get("/api/v2/trips/departures?" + parameters)).andExpect(status().isBadRequest());

        verifyNoInteractions(getDeparturesUseCase);
    }
}
