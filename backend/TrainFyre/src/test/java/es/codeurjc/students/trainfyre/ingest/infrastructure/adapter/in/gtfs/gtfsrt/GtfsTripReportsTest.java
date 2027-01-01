package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt;

import com.google.transit.realtime.GtfsRealtime.FeedEntity;
import com.google.transit.realtime.GtfsRealtime.FeedMessage;
import com.google.transit.realtime.GtfsRealtime.Position;
import com.google.transit.realtime.GtfsRealtime.TripDescriptor;
import com.google.transit.realtime.GtfsRealtime.TripDescriptor.ScheduleRelationship;
import com.google.transit.realtime.GtfsRealtime.TripUpdate;
import com.google.transit.realtime.GtfsRealtime.TripUpdate.StopTimeUpdate;
import com.google.transit.realtime.GtfsRealtime.VehiclePosition;
import com.google.transit.realtime.GtfsRealtime.VehiclePosition.VehicleStopStatus;
import es.codeurjc.students.trainfyre.ingest.domain.GeoPoint;
import es.codeurjc.students.trainfyre.ingest.domain.StopForecast;
import es.codeurjc.students.trainfyre.ingest.domain.TripCancelled;
import es.codeurjc.students.trainfyre.ingest.domain.TripForecast;
import es.codeurjc.students.trainfyre.ingest.domain.TripPosition;
import es.codeurjc.students.trainfyre.ingest.domain.TripReport;
import es.codeurjc.students.trainfyre.ingest.domain.VehicleStatus;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.renfe.RenfeTripMapping;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.GtfsFeedFixtures.arrivalAt;
import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.GtfsFeedFixtures.feed;
import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.GtfsFeedFixtures.forecast;
import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.GtfsFeedFixtures.position;
import static org.assertj.core.api.Assertions.assertThat;

/** With the ids and the labels of Renfe, whose strategy is the real one. */
class GtfsTripReportsTest {

    private static final GtfsTripMapping RENFE =
            new RenfeTripMapping(RenfeTripMapping.DEFAULT_POSITIONS_URL, RenfeTripMapping.DEFAULT_FORECASTS_URL);
    private static final long SEVEN_PAST_SEVEN = 1798398420L;

    private static Map<String, List<TripReport>> reportsOf(FeedEntity... entities) throws Exception {
        return GtfsTripReports.byMap(FeedMessage.parseFrom(feed(entities)), RENFE);
    }

    @Test
    void shouldTellWhereEachTrainIsByMapAndThatTheOnesInTransitHaveLeftTheStopThatRenfeNames() throws Exception {
        Map<String, List<TripReport>> reports = reportsOf(
                position("3060D23657C4", VehicleStopStatus.INCOMING_AT, "51003", "C4-23657-PLATF.(8)"),
                position("1060D27757C5", VehicleStopStatus.STOPPED_AT, "35607", "C5-27757"),
                position("3060D23659C4", VehicleStopStatus.IN_TRANSIT_TO, "51009", "C4-23659"));

        assertThat(reports).containsOnlyKeys("30", "10");
        assertThat(reports.get("30")).containsExactly(
                new TripPosition("3060D23657C4", VehicleStatus.ARRIVING, "51003", new GeoPoint(37.5, -5.25), "8"),
                new TripPosition("3060D23659C4", VehicleStatus.DEPARTED, "51009", new GeoPoint(37.5, -5.25), null));
        assertThat(reports.get("10")).containsExactly(
                new TripPosition("1060D27757C5", VehicleStatus.STOPPED, "35607", new GeoPoint(37.5, -5.25), null));
    }

    @Test
    void shouldLeaveAbsentTheStopAndTheCoordinatesThatTheProviderDoesNotKnow() throws Exception {
        FeedEntity train = FeedEntity.newBuilder().setId("VP")
                .setVehicle(VehiclePosition.newBuilder().setTrip(trip("3060D23665C4")).setStopId("00000")).build();

        assertThat(reportsOf(train).get("30")).containsExactly(
                new TripPosition("3060D23665C4", VehicleStatus.DEPARTED, null, null, null));
    }

    @Test
    void shouldTellWhenATrainIsExpectedAndTheStopsThatItSkips() throws Exception {
        StopTimeUpdate.Builder skipped = StopTimeUpdate.newBuilder().setStopId("05231")
                .setScheduleRelationship(StopTimeUpdate.ScheduleRelationship.SKIPPED);
        StopTimeUpdate.Builder unknown = StopTimeUpdate.newBuilder().setStopId("05233")
                .setScheduleRelationship(StopTimeUpdate.ScheduleRelationship.NO_DATA);

        assertThat(reportsOf(forecast("2060D70327C4", arrivalAt("05229", SEVEN_PAST_SEVEN), skipped, unknown)).get("20"))
                .containsExactly(new TripForecast("2060D70327C4", List.of(
                        new StopForecast("05229", Instant.parse("2026-12-27T19:07:00Z"), false),
                        new StopForecast("05231", null, true),
                        new StopForecast("05233", null, false))));
    }

    @Test
    void shouldTellTheTrainsThatAreCancelled() throws Exception {
        FeedEntity cancelled = FeedEntity.newBuilder().setId("TU").setTripUpdate(TripUpdate.newBuilder()
                .setTrip(trip("4160D24720C1").setScheduleRelationship(ScheduleRelationship.CANCELED))).build();

        assertThat(reportsOf(cancelled).get("41")).containsExactly(new TripCancelled("4160D24720C1"));
    }

    @ParameterizedTest(name = "a trip with the id \"{0}\"")
    @CsvSource({"''", "23657"})
    void shouldIgnoreWhatItCannotPlaceOnAMap(String tripId) throws Exception {
        assertThat(reportsOf(position(tripId, VehicleStopStatus.STOPPED_AT, "51003", ""))).isEmpty();
        assertThat(reportsOf(FeedEntity.newBuilder().setId("ALERT").build())).isEmpty();
    }

    @Test
    void shouldTellTheOtherTrainsWhenOneHasImpossibleCoordinates() throws Exception {
        FeedEntity broken = FeedEntity.newBuilder().setId("VP").setVehicle(VehiclePosition.newBuilder()
                .setTrip(trip("3060D23657C4")).setPosition(Position.newBuilder().setLatitude(900f).setLongitude(0f))).build();

        assertThat(reportsOf(broken, position("3060D23659C4", VehicleStopStatus.STOPPED_AT, "51009", "")).get("30"))
                .extracting(TripReport::tripExternalId).containsExactly("3060D23659C4");
    }

    private static TripDescriptor.Builder trip(String tripId) {
        return TripDescriptor.newBuilder().setTripId(tripId);
    }
}
