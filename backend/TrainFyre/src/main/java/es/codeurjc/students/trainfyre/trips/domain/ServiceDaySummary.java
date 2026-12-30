package es.codeurjc.students.trainfyre.trips.domain;

import es.codeurjc.students.trainfyre.trips.domain.event.TripSummary;
import org.jmolecules.ddd.annotation.ValueObject;

import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

/**
 * How the trips of a map went on a day.
 *
 * @param measured the trips whose final delay was measured, at the last stop or near the end
 * @param forecast the trips whose final delay is the one that the provider expected
 * @param medianDelay the one in the middle of the known ones, or {@code null} if there are none
 * @param maxDelay the highest one, or {@code null} if none is known
 */
@ValueObject
public record ServiceDaySummary(int trips, int measured, int forecast, int cancelled, Duration medianDelay, Duration maxDelay) {

    public static ServiceDaySummary of(Collection<TripSummary> trips) {
        List<Duration> delays = trips.stream().map(TripSummary::finalDelay).filter(Objects::nonNull).sorted().toList();
        int forecast = (int) trips.stream().filter(TripSummary::forecastDelay).count();
        int cancelled = (int) trips.stream().filter(TripSummary::cancelled).count();

        return new ServiceDaySummary(trips.size(), delays.size() - forecast, forecast, cancelled,
                delays.isEmpty() ? null : delays.get(delays.size() / 2),
                delays.isEmpty() ? null : delays.getLast());
    }
}
