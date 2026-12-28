package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt;

import com.google.transit.realtime.GtfsRealtime.Alert;
import com.google.transit.realtime.GtfsRealtime.EntitySelector;
import com.google.transit.realtime.GtfsRealtime.FeedEntity;
import com.google.transit.realtime.GtfsRealtime.FeedHeader;
import com.google.transit.realtime.GtfsRealtime.FeedMessage;
import com.google.transit.realtime.GtfsRealtime.Position;
import com.google.transit.realtime.GtfsRealtime.TimeRange;
import com.google.transit.realtime.GtfsRealtime.TranslatedString;
import com.google.transit.realtime.GtfsRealtime.TripDescriptor;
import com.google.transit.realtime.GtfsRealtime.TripUpdate.StopTimeEvent;
import com.google.transit.realtime.GtfsRealtime.TripUpdate.StopTimeUpdate;
import com.google.transit.realtime.GtfsRealtime.TripUpdate;
import com.google.transit.realtime.GtfsRealtime.VehicleDescriptor;
import com.google.transit.realtime.GtfsRealtime.VehiclePosition.VehicleStopStatus;
import com.google.transit.realtime.GtfsRealtime.VehiclePosition;

import java.util.Arrays;

/** Builds the protobuf of the feeds, with the fields the providers fill in the standard. */
public final class GtfsFeedFixtures {

    public static final byte[] EMPTY_FEED = feed();

    private GtfsFeedFixtures() {
    }

    /** The bytes of a valid feed with the given entities. */
    public static byte[] feed(FeedEntity... entities) {
        return feedAt(1796383806L, entities);
    }

    /** The same, of the given epoch second; zero is a feed that does not say when it was written. */
    public static byte[] feedAt(long epochSeconds, FeedEntity... entities) {
        return FeedMessage.newBuilder()
                .setHeader(FeedHeader.newBuilder().setGtfsRealtimeVersion("2.0").setTimestamp(epochSeconds))
                .addAllEntity(Arrays.asList(entities))
                .build()
                .toByteArray();
    }

    /** An alert with a description, an active period that began at the given epoch second and the given routes. */
    public static FeedEntity alert(String id, long startEpochSeconds, String text, String... routeIds) {
        Alert.Builder alert = alertWith(text, startEpochSeconds);
        Arrays.stream(routeIds).forEach(routeId -> alert.addInformedEntity(EntitySelector.newBuilder().setRouteId(routeId)));

        return entity(id, alert);
    }

    /** The position of a vehicle, as Renfe writes it. */
    public static FeedEntity position(String tripId, VehicleStopStatus status, String stopId, String label) {
        return FeedEntity.newBuilder().setId("VP_" + tripId).setVehicle(VehiclePosition.newBuilder()
                .setTrip(TripDescriptor.newBuilder().setTripId(tripId))
                .setCurrentStatus(status)
                .setStopId(stopId)
                .setPosition(Position.newBuilder().setLatitude(37.5f).setLongitude(-5.25f))
                .setVehicle(VehicleDescriptor.newBuilder().setLabel(label))).build();
    }

    /** What is expected of a trip at its next stops. */
    public static FeedEntity forecast(String tripId, StopTimeUpdate.Builder... stops) {
        TripUpdate.Builder update = TripUpdate.newBuilder().setTrip(TripDescriptor.newBuilder().setTripId(tripId));
        Arrays.stream(stops).forEach(update::addStopTimeUpdate);

        return FeedEntity.newBuilder().setId("TU_" + tripId).setTripUpdate(update).build();
    }

    public static StopTimeUpdate.Builder arrivalAt(String stopId, long epochSeconds) {
        return StopTimeUpdate.newBuilder().setStopId(stopId).setArrival(StopTimeEvent.newBuilder().setTime(epochSeconds));
    }

    /** An alert that informs about a stop and no route. */
    public static FeedEntity stopAlert(String id, long startEpochSeconds, String text, String stopId) {
        return entity(id, alertWith(text, startEpochSeconds).addInformedEntity(EntitySelector.newBuilder().setStopId(stopId)));
    }

    public static FeedEntity entity(String id, Alert.Builder alert) {
        return FeedEntity.newBuilder().setId(id).setAlert(alert).build();
    }

    /** An alert with a description and a start, without informed entities. */
    public static Alert.Builder alertWith(String text, long startEpochSeconds) {
        return Alert.newBuilder()
                .addActivePeriod(TimeRange.newBuilder().setStart(startEpochSeconds))
                .setDescriptionText(translated(text));
    }

    public static TranslatedString translated(String text) {
        return TranslatedString.newBuilder()
                .addTranslation(TranslatedString.Translation.newBuilder().setText(text).setLanguage("es"))
                .build();
    }
}
