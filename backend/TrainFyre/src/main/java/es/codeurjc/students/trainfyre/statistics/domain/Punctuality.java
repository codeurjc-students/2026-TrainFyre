package es.codeurjc.students.trainfyre.statistics.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.Duration;
import java.util.Collection;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/**
 * How a group of trips arrived. A cancelled one is not on time, and one whose arrival is not known does not count, so there are
 * no figures if less than half of them are known.
 *
 * @param delays how many trips had each delay; a delay without trips is not there
 * @param lateness the sum of the delays of the ones that were not on time
 */
@ValueObject
public record Punctuality(int trips, int cancelled, Map<DelayBand, Integer> delays, Duration lateness) {

    private static final int PERCENT = 100;

    public Punctuality {
        delays = Map.copyOf(delays);
    }

    public static Punctuality of(Collection<ServiceHour> hours) {
        int trips = 0;
        int cancelled = 0;
        Map<DelayBand, Integer> delays = new EnumMap<>(DelayBand.class);
        Duration lateness = Duration.ZERO;

        for (ServiceHour hour : hours) {
            trips += hour.planned();
            cancelled += hour.cancelled();
            hour.delays().forEach((band, count) -> delays.merge(band, count, Integer::sum));
            lateness = lateness.plus(hour.lateness());
        }

        return new Punctuality(trips, cancelled, delays, lateness);
    }

    /** The trips that count: the ones that were cancelled and the ones whose delay is known. */
    public int known() {
        return cancelled + arrived();
    }

    public int onTime() {
        return delays.entrySet().stream().filter(delay -> delay.getKey().isOnTime()).mapToInt(Map.Entry::getValue).sum();
    }

    /** How many of the known ones were on time, rounded down so that it is only 100 if all of them were. */
    public Optional<Integer> onTimePercentage() {
        return isKnown() ? Optional.of(onTime() * PERCENT / known()) : Optional.empty();
    }

    /** How late the ones that were not on time were; there is no mean if none was late. */
    public Optional<Duration> meanLateness() {
        int late = arrived() - onTime();

        return isKnown() && late > 0 ? Optional.of(lateness.dividedBy(late)) : Optional.empty();
    }

    public Optional<Integer> servicePercentage() {
        return Optional.empty();
    }

    public Optional<Integer> reliability() {
        return Optional.empty();
    }

    private int arrived() {
        return delays.values().stream().mapToInt(Integer::intValue).sum();
    }

    private boolean isKnown() {
        return known() > 0 && known() * 2 >= trips;
    }
}
