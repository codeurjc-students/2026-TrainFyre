package es.codeurjc.students.trainfyre.statistics.domain;

import lombok.Getter;
import org.jmolecules.ddd.annotation.AggregateRoot;
import org.jmolecules.ddd.annotation.Identity;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * The trips of a line on a service day. While the day can change they are kept one by one, each with the highest severity that
 * affects it. Once it is compacted only the summary of each hour is left, and nothing changes it any more. A day without trips
 * is a day without service.
 */
@AggregateRoot
@Getter
public class LineServiceDay {

    @Identity
    private final LineServiceDayId id;
    /** The optimistic locking token of the persistence: {@code null} until the day has been saved. */
    private final Long version;
    private boolean compacted;
    private List<ServedTrip> trips;
    private List<ServiceHour> hours;

    private LineServiceDay(LineServiceDayId id, Long version, boolean compacted, List<ServedTrip> trips, List<ServiceHour> hours) {
        this.id = Objects.requireNonNull(id, "id should not be null");
        this.version = version;
        this.compacted = compacted;
        this.trips = List.copyOf(trips);
        this.hours = List.copyOf(hours);
    }

    /** A day about which nothing is known yet. */
    public static LineServiceDay of(LineServiceDayId id) {
        return new LineServiceDay(id, null, false, List.of(), List.of());
    }

    /**
     * Rebuilds a day from its stored state, keeping its version.
     *
     * @throws NullPointerException if any argument is {@code null}
     */
    public static LineServiceDay reconstitute(LineServiceDayId id, Long version, boolean compacted, List<ServedTrip> trips,
                                              List<ServiceHour> hours) {
        Objects.requireNonNull(version, "version should not be null");

        return new LineServiceDay(id, version, compacted, trips, hours);
    }

    /**
     * Replaces its trips, keeping the severity of the ones that it already had.
     *
     * @return whether something changes; a compacted day never does
     */
    public boolean synchronizeWith(List<ServedTrip> newTrips) {
        Map<String, Severity> severities = new HashMap<>();
        trips.forEach(trip -> severities.put(trip.tripExternalId(), trip.affectedBy()));

        return replaceTrips(newTrips.stream().map(trip -> trip.affectedBy(severities.get(trip.tripExternalId()))).toList());
    }

    /**
     * Marks each trip with the highest severity of the incidences that affect it, and only with these ones, so a trip whose
     * incidence does not exist any more is not marked.
     *
     * @return whether something changes; a compacted day never does
     */
    public boolean assess(Collection<ReportedIncidence> incidences, Instant now) {
        List<ReportedIncidence> ofTheLine = incidences.stream().filter(incidence -> incidence.disturbs(id.line())).toList();
        return replaceTrips(trips.stream().map(trip -> trip.affectedBy(highestSeverity(ofTheLine, trip, now))).toList());
    }

    /**
     * Removes the trips that had not left when the line was withdrawn. A cancelled one stays, because it was going to run.
     *
     * @return whether something changes; a compacted day never does
     */
    public boolean withdraw(Instant withdrawnAt) {
        return replaceTrips(trips.stream().filter(trip -> trip.cancelled() || !trip.departure().isAfter(withdrawnAt)).toList());
    }

    /** Replaces the trips by the summary of each hour in which some of them should leave. */
    public void compact() {
        hours = hourlySummary();
        trips = List.of();
        compacted = true;
    }

    /** The summary of each hour in which some trips should leave, whether the day is compacted or not. */
    public List<ServiceHour> hourlySummary() {
        if (compacted) return hours;

        Map<Instant, List<ServedTrip>> byHour = trips.stream().collect(Collectors.groupingBy(
                trip -> trip.departure().truncatedTo(ChronoUnit.HOURS), TreeMap::new, Collectors.toList()));
        return byHour.entrySet().stream().map(hour -> ServiceHour.of(hour.getKey(), hour.getValue())).toList();
    }

    /** Whether it is known how any of its trips went: that it was cancelled, or how late it arrived. */
    public boolean hasKnownTrips() {
        return Punctuality.of(hourlySummary()).known() > 0;
    }

    private boolean replaceTrips(List<ServedTrip> newTrips) {
        if (compacted || trips.equals(newTrips)) return false;

        trips = newTrips;
        return true;
    }

    private static Severity highestSeverity(Collection<ReportedIncidence> incidences, ServedTrip trip, Instant now) {
        return incidences.stream()
                .filter(incidence -> incidence.coincidesWith(trip, now))
                .map(ReportedIncidence::severity)
                .min(Comparator.naturalOrder())
                .orElse(null);
    }
}
