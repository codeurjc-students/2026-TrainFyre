package es.codeurjc.students.trainfyre.statistics.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.Duration;
import java.util.Collection;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * How a group of trips arrived and how reliable they were. A cancelled one is not on time, and one whose arrival is not known does
 * not count, so there are no figures if less than half of them are known.
 *
 * @param affected how many of the trips that were not cancelled each severity affects; a severity without trips is not there
 * @param delays the trips that had each delay; a delay without trips is not there
 */
@ValueObject
public record Punctuality(int trips, int cancelled, Map<Severity, Integer> affected, Map<DelayBand, DelayTotal> delays) {

    private static final int PERCENT = 100;

    public Punctuality {
        affected = Map.copyOf(affected);
        delays = Map.copyOf(delays);
    }

    public static Punctuality of(Collection<ServiceHour> hours) {
        int trips = 0;
        int cancelled = 0;
        Map<Severity, Integer> affected = new EnumMap<>(Severity.class);
        Map<DelayBand, DelayTotal> delays = new EnumMap<>(DelayBand.class);

        for (ServiceHour hour : hours) {
            trips += hour.planned();
            cancelled += hour.cancelled();
            hour.affected().forEach((severity, count) -> affected.merge(severity, count, Integer::sum));
            hour.delays().forEach((band, total) -> delays.merge(band, total, DelayTotal::plus));
        }

        return new Punctuality(trips, cancelled, affected, delays);
    }

    /** The trips that count: the ones that were cancelled and the ones whose delay is known. */
    public int known() {
        return cancelled + arrived();
    }

    public int onTime() {
        return totalOf(DelayBand::isOnTime).trips();
    }

    public int tripsWith(DelayBand band) {
        return totalOf(band::equals).trips();
    }

    /** How many of the known ones were on time, rounded down so that it is only 100 if all of them were. */
    public Optional<Integer> onTimePercentage() {
        return isKnown() ? Optional.of(onTime() * PERCENT / known()) : Optional.empty();
    }

    /** How late the ones that were not on time were; there is no mean if none was late. */
    public Optional<Duration> meanLateness() {
        DelayTotal late = totalOf(band -> !band.isOnTime());

        return isKnown() && late.trips() > 0 ? Optional.of(late.total().dividedBy(late.trips())) : Optional.empty();
    }

    /**
     * How much of the planned service was given, rounded down. A cancelled trip is lost, and so is one that met a critical
     * incidence; one that met a high one counts as half, because only a part of its line did not run. What the other severities
     * cause is already in the delays and the cancelled trips.
     */
    public Optional<Integer> servicePercentage() {
        if (trips == 0) return Optional.empty();

        int lostHalves = 2 * (cancelled + affectedBy(Severity.CRITICAL)) + affectedBy(Severity.HIGH);
        return Optional.of((2 * trips - lostHalves) * PERCENT / (2 * trips));
    }

    /** The score, from 0 to 100: the mean of the punctuality and the service, rounded down. Without punctuality there is none. */
    public Optional<Integer> reliability() {
        return onTimePercentage().flatMap(onTime -> servicePercentage().map(service -> (onTime + service) / 2));
    }

    private int affectedBy(Severity severity) {
        return affected.getOrDefault(severity, 0);
    }

    private int arrived() {
        return totalOf(_ -> true).trips();
    }

    private DelayTotal totalOf(Predicate<DelayBand> bands) {
        return delays.entrySet().stream()
                .filter(delay -> bands.test(delay.getKey()))
                .map(Map.Entry::getValue)
                .reduce(new DelayTotal(0, Duration.ZERO), DelayTotal::plus);
    }

    private boolean isKnown() {
        return known() > 0 && known() * 2 >= trips;
    }
}
