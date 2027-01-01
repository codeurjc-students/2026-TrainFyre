package es.codeurjc.students.trainfyre.statistics.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;

/**
 * The summary of the trips that should leave in an hour.
 *
 * @param affected how many of the trips that were not cancelled each severity affects, so that none is counted twice; a
 *                 severity without trips is not there
 * @param delays the trips that had each delay; the ones whose delay is not known are not there
 * @param forecastDelays how many of those delays are the ones that the provider expected, because nobody saw the arrival
 */
@ValueObject
public record ServiceHour(Instant start, int planned, int cancelled, int withSkippedCalls,
                          Map<Severity, Integer> affected, Map<DelayBand, DelayTotal> delays, int forecastDelays) {

    public ServiceHour {
        Objects.requireNonNull(start, "start should not be null");
        affected = Map.copyOf(affected);
        delays = Map.copyOf(delays);
    }

    public static ServiceHour of(Instant start, Collection<ServedTrip> trips) {
        Map<Severity, Integer> affected = new EnumMap<>(Severity.class);
        Map<DelayBand, DelayTotal> delays = new EnumMap<>(DelayBand.class);

        for (ServedTrip trip : trips) {
            if (trip.affectedBy() != null && !trip.cancelled()) affected.merge(trip.affectedBy(), 1, Integer::sum);
            if (trip.finalDelay() != null) {
                Duration delay = trip.finalDelay().delay();
                delays.merge(DelayBand.of(delay), DelayTotal.of(delay), DelayTotal::plus);
            }
        }

        return new ServiceHour(start, trips.size(),
                count(trips, ServedTrip::cancelled),
                count(trips, trip -> trip.skippedCalls() > 0),
                affected, delays, count(trips, trip -> trip.finalDelay() != null && trip.finalDelay().forecast()));
    }

    private static int count(Collection<ServedTrip> trips, Predicate<ServedTrip> condition) {
        return (int) trips.stream().filter(condition).count();
    }
}
