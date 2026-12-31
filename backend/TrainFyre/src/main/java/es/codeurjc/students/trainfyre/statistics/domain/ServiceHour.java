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
 * The summary of the trips that should leave in an hour. {@code cancelledUnaffected} added to the {@code affected} ones gives
 * the trips that had a problem, without counting any twice.
 *
 * @param cancelledUnaffected the cancelled ones that no incidence affects
 * @param affected how many trips each severity affects; a severity without trips is not there
 * @param delays how many trips had each delay; the ones whose delay is not known are not there
 * @param forecastDelays how many of those delays are the ones that the provider expected, because nobody saw the arrival
 * @param totalDelays the sum of the delays of the trips in each of {@code delays}, where one that was early counts as zero
 */
@ValueObject
public record ServiceHour(Instant start, int planned, int cancelled, int cancelledUnaffected, int withSkippedCalls,
                          Map<Severity, Integer> affected, Map<DelayBand, Integer> delays, int forecastDelays,
                          Map<DelayBand, Duration> totalDelays) {

    public ServiceHour {
        Objects.requireNonNull(start, "start should not be null");
        affected = Map.copyOf(affected);
        delays = Map.copyOf(delays);
        totalDelays = Map.copyOf(totalDelays);
    }

    public static ServiceHour of(Instant start, Collection<ServedTrip> trips) {
        Map<Severity, Integer> affected = new EnumMap<>(Severity.class);
        Map<DelayBand, Integer> delays = new EnumMap<>(DelayBand.class);
        Map<DelayBand, Duration> totalDelays = new EnumMap<>(DelayBand.class);

        for (ServedTrip trip : trips) {
            if (trip.affectedBy() != null) affected.merge(trip.affectedBy(), 1, Integer::sum);
            if (trip.finalDelay() != null) {
                DelayBand band = DelayBand.of(trip.finalDelay());
                delays.merge(band, 1, Integer::sum);
                totalDelays.merge(band, trip.finalDelay().isPositive() ? trip.finalDelay() : Duration.ZERO, Duration::plus);
            }
        }

        return new ServiceHour(start, trips.size(),
                count(trips, ServedTrip::cancelled),
                count(trips, trip -> trip.cancelled() && trip.affectedBy() == null),
                count(trips, trip -> trip.skippedCalls() > 0),
                affected, delays, count(trips, ServedTrip::forecastDelay), totalDelays);
    }

    /** The sum of the delays of the trips that were not on time. */
    Duration lateness() {
        return totalDelays.entrySet().stream()
                .filter(total -> !total.getKey().isOnTime())
                .map(Map.Entry::getValue)
                .reduce(Duration.ZERO, Duration::plus);
    }

    private static int count(Collection<ServedTrip> trips, Predicate<ServedTrip> condition) {
        return (int) trips.stream().filter(condition).count();
    }
}
