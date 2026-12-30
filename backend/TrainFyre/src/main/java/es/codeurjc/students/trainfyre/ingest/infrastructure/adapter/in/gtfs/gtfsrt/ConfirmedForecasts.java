package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt;

import es.codeurjc.students.trainfyre.ingest.domain.StopForecast;
import es.codeurjc.students.trainfyre.ingest.domain.TripForecast;
import es.codeurjc.students.trainfyre.ingest.domain.TripReport;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Leaves out the hours that a feed expects for a single reading, because a feed can place many trains hours later for a moment.
 * An hour is reported when the last two readings of its stop agree. What else a forecast says is always reported.
 */
final class ConfirmedForecasts {

    private static final Duration TOLERANCE = Duration.ofMinutes(5);

    private Map<TripStop, Instant> lastReading = Map.of();

    /** The reports of each map in a new reading of the feed. */
    Map<String, List<TripReport>> of(Map<String, List<TripReport>> reports) {
        Map<TripStop, Instant> reading = new HashMap<>();
        Map<String, List<TripReport>> confirmed = new LinkedHashMap<>();
        reports.forEach((map, ofTheMap) -> confirmed.put(map, ofTheMap.stream()
                .map(report -> report instanceof TripForecast forecast ? confirm(forecast, reading) : report)
                .toList()));
        lastReading = reading;

        return confirmed;
    }

    private TripReport confirm(TripForecast forecast, Map<TripStop, Instant> reading) {
        return new TripForecast(forecast.tripExternalId(), forecast.stops().stream()
                .filter(stop -> stop.skipped() || stop.arrival() == null || isConfirmed(forecast.tripExternalId(), stop, reading))
                .toList());
    }

    private boolean isConfirmed(String tripExternalId, StopForecast stop, Map<TripStop, Instant> reading) {
        TripStop key = new TripStop(tripExternalId, stop.stopExternalId());
        reading.put(key, stop.arrival());
        Instant last = lastReading.get(key);

        return last != null && Duration.between(last, stop.arrival()).abs().compareTo(TOLERANCE) <= 0;
    }

    private record TripStop(String tripExternalId, String stopExternalId) {
    }
}
