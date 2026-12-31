package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic;

import es.codeurjc.students.trainfyre.ingest.domain.NetworkMapReported;
import es.codeurjc.students.trainfyre.ingest.domain.ScheduledTrip;
import es.codeurjc.students.trainfyre.ingest.domain.TimetableReported;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Reads the timetable of a GTFS static feed: the trips of each line of its maps, for today and the next days. The trips are
 * joined by line, as the maps do, and the ones of a route that is not in the maps are left out.
 * <p>
 * Nothing is reported for a day on which a map has no trips, because the feed may not reach it and that is not the same as a
 * day without service. Neither is a day on which less than half of its lines have trips, because a feed can be published almost
 * empty. A trip whose stops cannot be read, or that has less than two, is left out and counted.
 * <p>
 * The file of the hours may take hundreds of megabytes, so only the trips of these days are kept, and they are turned into
 * reports one by one, as the caller asks for them.
 */
@Slf4j
@RequiredArgsConstructor
final class GtfsTimetableReader {

    private static final int DAYS_AFTER_TODAY = 7;
    private static final String TRIPS_FILE = "trips.txt";
    private static final String STOP_TIMES_FILE = "stop_times.txt";
    private static final String TRIP_ID = "trip_id";
    private static final String ROUTE_ID = "route_id";
    private static final String SERVICE_ID = "service_id";
    private static final String ARRIVAL_TIME = "arrival_time";
    private static final String DEPARTURE_TIME = "departure_time";
    private static final String STOP_ID = "stop_id";
    private static final String STOP_SEQUENCE = "stop_sequence";

    private final GtfsTimetableMapping mapping;
    private final List<NetworkMapReported> maps;
    private final Instant importedAt;

    /**
     * @throws IOException if the zip has no calendar, trips or hours, or none of its trips can be used
     */
    GtfsTimetable read(byte[] zip) throws IOException {
        Map<String, GtfsTrip> trips = readTrips(zip, ServiceCalendar.read(zip));
        readStopTimes(zip, trips);

        Map<MapLine, List<GtfsTrip>> usableTrips = trips.values().stream()
                .filter(GtfsTrip::isUsable)
                .collect(Collectors.groupingBy(GtfsTrip::line));
        int unusable = trips.size() - usableTrips.values().stream().mapToInt(List::size).sum();
        if (unusable > 0 && usableTrips.isEmpty()) throw new IOException("the GTFS feed has no trip with its hours");
        if (unusable > 0) log.info("{} trips of {} are left out because their stops do not make a trip", unusable, mapping.provider());

        Map<Boolean, List<MapDay>> days = maps.stream()
                .flatMap(map -> daysInTheCalendar(map, usableTrips).stream())
                .collect(Collectors.partitioningBy(day -> day.linesIn(usableTrips) * 2 >= day.map().lines().size()));
        List<MapDay> reported = days.get(true);
        List<MapDay> almostEmpty = days.get(false);
        almostEmpty.forEach(day -> log.warn("The timetable of the {} map {} on {} is left out: only {} of its {} lines have trips",
                mapping.provider(), day.map().externalId(), day.date(), day.linesIn(usableTrips), day.map().lines().size()));

        return new GtfsTimetable(
                reported.stream().flatMap(day -> reportsOf(day, usableTrips)), !reported.isEmpty() && almostEmpty.isEmpty());
    }

    /** The days of a map until the last one with trips: the calendar of the feed may end before the last day that is read. */
    private List<MapDay> daysInTheCalendar(NetworkMapReported map, Map<MapLine, List<GtfsTrip>> trips) {
        List<MapDay> days = daysOf(map).stream().map(day -> new MapDay(map, day)).toList();
        int end = days.size();
        while (end > 0 && days.get(end - 1).linesIn(trips) == 0) end--;

        return days.subList(0, end);
    }

    private record MapDay(NetworkMapReported map, LocalDate date) {

        /** How many lines of the map have trips on the day. */
        private long linesIn(Map<MapLine, List<GtfsTrip>> trips) {
            return map.lines().stream()
                    .map(line -> trips.getOrDefault(new MapLine(map.externalId(), line.externalId()), List.of()))
                    .filter(ofTheLine -> ofTheLine.stream().anyMatch(trip -> trip.runsOn(date)))
                    .count();
        }
    }

    private List<LocalDate> daysOf(NetworkMapReported map) {
        LocalDate today = importedAt.atZone(map.description().timezone()).toLocalDate();

        return today.datesUntil(today.plusDays(DAYS_AFTER_TODAY + 1L)).toList();
    }

    private Stream<TimetableReported> reportsOf(MapDay day, Map<MapLine, List<GtfsTrip>> trips) {
        return day.map().lines().stream()
                .map(line -> new MapLine(day.map().externalId(), line.externalId()))
                .map(line -> reportOf(day.map(), line, day.date(), trips.getOrDefault(line, List.of())));
    }

    private TimetableReported reportOf(NetworkMapReported map, MapLine line, LocalDate day, List<GtfsTrip> trips) {
        Map<String, Integer> names = new HashMap<>();
        List<ScheduledTrip> tripsOfTheDay = tripsOn(day, trips).stream()
                .map(trip -> trip.on(day, map.description().timezone(), nameOf(trip, names)))
                .toList();

        return new TimetableReported(
                mapping.provider(), line.mapExternalId(), line.lineExternalId(), day, map.description().timezone(), importedAt,
                tripsOfTheDay, mapping.keepsDetail());
    }

    /**
     * The trips of a day, in the order of the file. Without an id of their own, the ones that are equal are the same trip, which
     * the feed repeats when two of its services run on the day, as on some holidays.
     */
    private Collection<GtfsTrip> tripsOn(LocalDate day, List<GtfsTrip> trips) {
        List<GtfsTrip> tripsOfTheDay = trips.stream().filter(trip -> trip.runsOn(day)).toList();

        return mapping.keepsTripIds() ? tripsOfTheDay : new LinkedHashSet<>(tripsOfTheDay);
    }

    /** The external id of a trip. Of the ones that leave at once, as a reinforcement does, the second one ends in {@code -2}. */
    private String nameOf(GtfsTrip trip, Map<String, Integer> names) {
        if (mapping.keepsTripIds()) return trip.externalId();

        String name = trip.nameByDeparture();
        int times = names.merge(name, 1, Integer::sum);
        return times == 1 ? name : name + "-" + times;
    }

    /** The trips by id of the lines of the maps that run on any of the days, in the order of the file. */
    private Map<String, GtfsTrip> readTrips(byte[] zip, ServiceCalendar calendar) throws IOException {
        Map<MapLine, List<LocalDate>> daysByLine = new HashMap<>();
        maps.forEach(map -> map.lines().forEach(line -> daysByLine.put(new MapLine(map.externalId(), line.externalId()), daysOf(map))));

        Map<String, GtfsTrip> trips = new LinkedHashMap<>();
        requireRows(zip, TRIPS_FILE, List.of(TRIP_ID, ROUTE_ID, SERVICE_ID), file -> {
            MapLine line = mapping.lineOf(file.value(ROUTE_ID)).orElse(null);
            List<LocalDate> days = daysByLine.getOrDefault(line, List.of()).stream()
                    .filter(day -> calendar.runsOn(file.value(SERVICE_ID), day))
                    .toList();
            String tripId = file.value(TRIP_ID);
            if (tripId != null && !days.isEmpty()) {
                trips.putIfAbsent(tripId, new GtfsTrip(tripId, file.value("trip_headsign"), file.value("direction_id"), line, days));
            }
        });
        return trips;
    }

    private static void readStopTimes(byte[] zip, Map<String, GtfsTrip> trips) throws IOException {
        requireRows(zip, STOP_TIMES_FILE, List.of(TRIP_ID, ARRIVAL_TIME, DEPARTURE_TIME, STOP_ID, STOP_SEQUENCE), file -> {
            GtfsTrip trip = trips.get(file.value(TRIP_ID));
            if (trip != null) {
                trip.addStopTime(file.value(STOP_SEQUENCE), file.value(STOP_ID), file.value(ARRIVAL_TIME), file.value(DEPARTURE_TIME));
            }
        });
    }

    private static void requireRows(byte[] zip, String fileName, List<String> columns, GtfsZip.TableReader rowReader) throws IOException {
        if (!GtfsZip.readRows(zip, fileName, columns, rowReader)) throw new IOException("the GTFS feed has no " + fileName);
    }
}
