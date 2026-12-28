package es.codeurjc.students.trainfyre.statistics.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/**
 * The summary of the trips that should leave in an hour. {@code cancelledUnaffected} added to the {@code affected} ones gives
 * the trips that had a problem, without counting any twice.
 *
 * @param cancelledUnaffected the cancelled ones that no incidence affects
 * @param affected how many trips each severity affects; a severity without trips is not there
 * @param delays how many trips had each delay; the ones whose delay is not known are not there
 * @param forecastDelays how many of those delays are the ones that the provider expected, because nobody saw the arrival
 * @param totalDelay the sum of the delays, where a trip that was early counts as zero
 */
@ValueObject
public record ServiceHour(Instant start, int planned, int cancelled, int cancelledUnaffected, int withSkippedCalls,
                          Map<Severity, Integer> affected, Map<DelayBand, Integer> delays, int forecastDelays,
                          Duration totalDelay) {

    public ServiceHour {
        Objects.requireNonNull(start, "start should not be null");
        affected = Map.copyOf(affected);
        delays = Map.copyOf(delays);
        Objects.requireNonNull(totalDelay, "total delay should not be null");
    }

    public static ServiceHour of(Instant start, Collection<ServedTrip> trips) {
        Map<Severity, Integer> affected = new EnumMap<>(Severity.class);
        Map<DelayBand, Integer> delays = new EnumMap<>(DelayBand.class);
        int cancelled = 0;
        int cancelledUnaffected = 0;
        int withSkippedCalls = 0;
        int forecastDelays = 0;
        Duration totalDelay = Duration.ZERO;

        for (ServedTrip trip : trips) {
            if (trip.cancelled()) cancelled++;
            if (trip.cancelled() && trip.affectedBy() == null) cancelledUnaffected++;
            if (trip.skippedCalls() > 0) withSkippedCalls++;
            if (trip.forecastDelay()) forecastDelays++;
            if (trip.affectedBy() != null) affected.merge(trip.affectedBy(), 1, Integer::sum);
            if (trip.finalDelay() != null) {
                delays.merge(DelayBand.of(trip.finalDelay()), 1, Integer::sum);
                if (trip.finalDelay().isPositive()) totalDelay = totalDelay.plus(trip.finalDelay());
            }
        }

        return new ServiceHour(
                start, trips.size(), cancelled, cancelledUnaffected, withSkippedCalls, affected, delays, forecastDelays, totalDelay);
    }
}
