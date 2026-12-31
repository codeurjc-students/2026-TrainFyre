package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic;

import es.codeurjc.students.trainfyre.ingest.domain.ScheduledCall;
import es.codeurjc.students.trainfyre.ingest.domain.ScheduledTrip;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * A trip of a GTFS feed while it is read: the days that it runs and its stops, whose hours only become instants on a day.
 * Two trips are equal if they are the same journey, whatever their ids and their days: the same line, direction, headsign and stops
 * at the same hours.
 */
@EqualsAndHashCode
final class GtfsTrip {

    private static final Comparator<StopTime> BY_SEQUENCE = Comparator.comparingInt(StopTime::sequence);

    @EqualsAndHashCode.Exclude
    private final String externalId;
    private final String headsign;
    private final String direction;
    private final MapLine line;
    @EqualsAndHashCode.Exclude
    private final List<LocalDate> days;
    private final List<StopTime> stopTimes = new ArrayList<>();
    private boolean readable = true;

    /** The hours are kept in seconds, because a feed can have millions of them and an object for each one takes twice as much. */
    private record StopTime(int sequence, String stopId, int arrival, int departure) {
    }

    GtfsTrip(String externalId, String headsign, String direction, MapLine line, List<LocalDate> days) {
        this.externalId = externalId;
        this.headsign = headsign;
        this.direction = direction;
        this.line = line;
        this.days = List.copyOf(days);
    }

    MapLine line() {
        return line;
    }

    String externalId() {
        return externalId;
    }

    /** Its line, its direction and the hour it leaves: {@code 001-0-07:00}. */
    String nameByDeparture() {
        int departure = stopTimes.stream().min(BY_SEQUENCE).orElseThrow().departure();

        return "%s-%s-%s".formatted(line.lineExternalId(), direction, new GtfsTime(departure));
    }

    boolean runsOn(LocalDate day) {
        return days.contains(day);
    }

    /** Adds a stop as it is written. One that cannot be read makes the whole trip unusable, because it would skip a stop. */
    void addStopTime(String sequence, String stopId, String arrival, String departure) {
        try {
            if (stopId == null) throw new IllegalArgumentException("a stop time has no stop");
            // Thousands of trips repeat the same few stops, so all of them share the text.
            stopTimes.add(new StopTime(
                    Integer.parseInt(sequence), stopId.intern(), GtfsTime.parse(arrival).seconds(), GtfsTime.parse(departure).seconds()));
        } catch (IllegalArgumentException unreadable) {
            readable = false;
        }
    }

    /** Whether its stops make a trip, which does not depend on the day. */
    boolean isUsable() {
        try {
            return readable && on(LocalDate.EPOCH, ZoneOffset.UTC, externalId) != null;
        } catch (IllegalArgumentException notATrip) {
            return false;
        }
    }

    /**
     * @param name the external id that it is reported with
     * @throws IllegalArgumentException if its stops do not make a trip
     */
    ScheduledTrip on(LocalDate day, ZoneId timezone, String name) {
        return new ScheduledTrip(name, headsign, stopTimes.stream()
                .sorted(BY_SEQUENCE)
                .map(stop -> new ScheduledCall(stop.stopId(),
                        new GtfsTime(stop.arrival()).on(day, timezone), new GtfsTime(stop.departure()).on(day, timezone)))
                .toList());
    }
}
