package es.codeurjc.students.trainfyre.trips.infrastructure.adapter.in.web;

import es.codeurjc.students.trainfyre.common.domain.LineSource;
import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.security.infrastructure.adapter.in.jwt.AuthenticatedUserJwtConverter;
import es.codeurjc.students.trainfyre.security.infrastructure.config.JwtConfiguration;
import es.codeurjc.students.trainfyre.security.infrastructure.config.SecurityConfiguration;
import es.codeurjc.students.trainfyre.trips.application.port.in.GetRunningTripsUseCase;
import es.codeurjc.students.trainfyre.trips.application.port.in.query.GetRunningTripsQuery;
import es.codeurjc.students.trainfyre.trips.domain.Forecast;
import es.codeurjc.students.trainfyre.trips.domain.GeoPoint;
import es.codeurjc.students.trainfyre.trips.domain.Sighting;
import es.codeurjc.students.trainfyre.trips.domain.StopForecast;
import es.codeurjc.students.trainfyre.trips.domain.Trip;
import es.codeurjc.students.trainfyre.trips.domain.VehicleStatus;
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

import static es.codeurjc.students.trainfyre.trips.TripTestBuilder.aTrip;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RunningTripController.class)
@Import({SecurityConfiguration.class, JwtConfiguration.class, AuthenticatedUserJwtConverter.class})
class RunningTripControllerIntegrationTest {

    private static final String OF_THE_C5 = "/api/v2/trips/running?provider=renfe&mapExternalId=10&lineExternalId=C5";
    private static final Instant NOW = Instant.parse("2026-12-28T07:30:20Z");
    private static final Instant SEEN_AT = Instant.parse("2026-12-28T07:30:00Z");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GetRunningTripsUseCase getRunningTripsUseCase;

    @MockitoBean
    private Clock clock;

    @BeforeEach
    void setUp() {
        when(clock.instant()).thenReturn(NOW);
    }

    private void givenRunning(Trip... trips) {
        when(getRunningTripsUseCase.execute(new GetRunningTripsQuery(new LineSource(new DataSource("renfe", "10"), "C5"), NOW))).thenReturn(List.of(trips));
    }

    @Test
    void shouldAnswerToAnyoneWhereTheTrainOfEachRunningTripIsAndHowLate() throws Exception {
        Trip trip = aTrip("T1").build();
        trip.apply(new Forecast(List.of(new StopForecast("35001", Instant.parse("2026-12-28T08:04:10Z"), false))));
        trip.apply(new Sighting(SEEN_AT.minusSeconds(20), VehicleStatus.IN_TRANSIT, "35012", new GeoPoint(40.24, -3.75), null));
        trip.apply(new Sighting(SEEN_AT, VehicleStatus.ARRIVING, "35001", new GeoPoint(40.25, -3.75), "9AM"));
        givenRunning(trip);

        mockMvc.perform(get(OF_THE_C5)).andExpect(status().isOk()).andExpect(content().json("""
                [{
                  "tripExternalId": "T1", "stopExternalIds": ["35012", "35001"], "currentStop": 1, "status": "ARRIVING",
                  "latitude": 40.25, "longitude": -3.75, "platform": "9AM", "delaySeconds": 250, "seenAt": "2026-12-28T07:30:00Z"
                }]""", JsonCompareMode.STRICT));
    }

    @Test
    void shouldAnswerThatATrainThatHasLeftAStopIsInTransitToTheNextOne() throws Exception {
        Trip trip = aTrip("T1").build();
        trip.apply(new Sighting(SEEN_AT, VehicleStatus.DEPARTED, "35012", null, null));
        givenRunning(trip);

        mockMvc.perform(get(OF_THE_C5)).andExpect(status().isOk())
                .andExpect(content().json("[{\"tripExternalId\": \"T1\", \"currentStop\": 1, \"status\": \"IN_TRANSIT\"}]"));
    }

    @Test
    void shouldAnswerNullToWhatTheProviderDoesNotSay() throws Exception {
        Trip trip = aTrip("T1").build();
        trip.apply(new Sighting(SEEN_AT, VehicleStatus.IN_TRANSIT, null, null, null));
        givenRunning(trip);

        mockMvc.perform(get(OF_THE_C5)).andExpect(status().isOk()).andExpect(content().json("""
                [{
                  "tripExternalId": "T1", "stopExternalIds": ["35012", "35001"], "currentStop": null, "status": "IN_TRANSIT",
                  "latitude": null, "longitude": null, "platform": null, "delaySeconds": null, "seenAt": "2026-12-28T07:30:00Z"
                }]""", JsonCompareMode.STRICT));
    }

    @Test
    void shouldAnswerAnEmptyListWhenNoTripIsRunning() throws Exception {
        givenRunning();

        mockMvc.perform(get(OF_THE_C5)).andExpect(status().isOk()).andExpect(content().json("[]", JsonCompareMode.STRICT));
    }

    @ParameterizedTest
    @ValueSource(strings = {"mapExternalId=10&lineExternalId=C5", "provider=renfe&lineExternalId=C5", "provider=renfe&mapExternalId=10",
            "provider=&mapExternalId=10&lineExternalId=C5", "provider=renfe&mapExternalId=&lineExternalId=C5", "provider=renfe&mapExternalId=10&lineExternalId="})
    void shouldRejectARequestWithoutTheWholeLine(String parameters) throws Exception {
        mockMvc.perform(get("/api/v2/trips/running?" + parameters)).andExpect(status().isBadRequest());

        verifyNoInteractions(getRunningTripsUseCase);
    }
}
