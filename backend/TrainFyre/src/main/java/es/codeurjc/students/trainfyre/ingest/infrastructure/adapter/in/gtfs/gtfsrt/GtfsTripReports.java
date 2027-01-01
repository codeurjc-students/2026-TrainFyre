package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt;

import com.google.transit.realtime.GtfsRealtime.FeedEntity;
import com.google.transit.realtime.GtfsRealtime.FeedMessage;
import com.google.transit.realtime.GtfsRealtime.TripDescriptor;
import com.google.transit.realtime.GtfsRealtime.TripDescriptor.ScheduleRelationship;
import com.google.transit.realtime.GtfsRealtime.TripUpdate;
import com.google.transit.realtime.GtfsRealtime.TripUpdate.StopTimeUpdate;
import com.google.transit.realtime.GtfsRealtime.VehiclePosition;
import es.codeurjc.students.trainfyre.ingest.domain.GeoPoint;
import es.codeurjc.students.trainfyre.ingest.domain.StopForecast;
import es.codeurjc.students.trainfyre.ingest.domain.TripCancelled;
import es.codeurjc.students.trainfyre.ingest.domain.TripForecast;
import es.codeurjc.students.trainfyre.ingest.domain.TripPosition;
import es.codeurjc.students.trainfyre.ingest.domain.TripReport;
import es.codeurjc.students.trainfyre.ingest.domain.VehicleStatus;
import lombok.extern.slf4j.Slf4j;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What a GTFS-Realtime feed says of each trip, by the external id of its map and in the order of the feed. What cannot be
 * placed on a map, or cannot be translated, is left out.
 */
@Slf4j
final class GtfsTripReports {

    private GtfsTripReports() {
    }

    static Map<String, List<TripReport>> byMap(FeedMessage feed, GtfsTripMapping mapping) {
        Map<String, List<TripReport>> reports = new LinkedHashMap<>();
        for (FeedEntity entity : feed.getEntityList()) {
            if (!entity.hasVehicle() && !entity.hasTripUpdate()) continue;

            mapping.mapOf(tripOf(entity).getTripId()).ifPresent(map -> {
                try {
                    TripReport report = entity.hasVehicle() ? toPosition(entity.getVehicle(), mapping) : toForecast(entity.getTripUpdate());
                    reports.computeIfAbsent(map, key -> new ArrayList<>()).add(report);
                } catch (IllegalArgumentException e) {
                    log.debug("The {} trip {} could not be translated", mapping.provider(), entity.getId(), e);
                }
            });
        }
        return reports;
    }

    private static TripDescriptor tripOf(FeedEntity entity) {
        return entity.hasVehicle() ? entity.getVehicle().getTrip() : entity.getTripUpdate().getTrip();
    }

    private static TripReport toPosition(VehiclePosition vehicle, GtfsTripMapping mapping) {
        return new TripPosition(
                vehicle.getTrip().getTripId(),
                switch (vehicle.getCurrentStatus()) {
                    case INCOMING_AT -> VehicleStatus.ARRIVING;
                    case STOPPED_AT -> VehicleStatus.STOPPED;
                    case IN_TRANSIT_TO -> mapping.statusInTransit();
                },
                mapping.isStop(vehicle.getStopId()) ? vehicle.getStopId() : null,
                vehicle.hasPosition() ? new GeoPoint(vehicle.getPosition().getLatitude(), vehicle.getPosition().getLongitude()) : null,
                mapping.platformIn(vehicle.getVehicle().getLabel()).orElse(null));
    }

    private static TripReport toForecast(TripUpdate update) {
        String tripId = update.getTrip().getTripId();
        if (update.getTrip().getScheduleRelationship() == ScheduleRelationship.CANCELED) return new TripCancelled(tripId);

        return new TripForecast(tripId, update.getStopTimeUpdateList().stream().map(GtfsTripReports::toStopForecast).toList());
    }

    private static StopForecast toStopForecast(StopTimeUpdate stop) {
        return new StopForecast(
                stop.getStopId(),
                stop.getArrival().hasTime() ? Instant.ofEpochSecond(stop.getArrival().getTime()) : null,
                stop.getScheduleRelationship() == StopTimeUpdate.ScheduleRelationship.SKIPPED);
    }
}
