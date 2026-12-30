package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic;

import es.codeurjc.students.trainfyre.ingest.domain.GeoPoint;
import es.codeurjc.students.trainfyre.ingest.domain.ReportedStop;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Reads where the trips of a GTFS static feed stop. The file of the hours may take hundreds of megabytes, so only one trip is
 * kept at a time, and then the pattern that it shares with others. A trip with a stop that cannot be read, or with less than
 * two, is left out, because its pattern would skip a stop.
 */
final class GtfsStopsReader {

    private static final String STOPS_FILE = "stops.txt";
    private static final String TRIPS_FILE = "trips.txt";
    private static final String STOP_TIMES_FILE = "stop_times.txt";
    private static final String STOP_ID = "stop_id";
    private static final String TRIP_ID = "trip_id";
    private static final String ROUTE_ID = "route_id";
    private static final String STOP_SEQUENCE = "stop_sequence";
    private static final int MIN_STOPS = 2;

    private final Map<String, ReportedStop> stops = new HashMap<>();
    private final Map<String, TripRow> trips = new HashMap<>();
    private final Set<String> endedTripIds = new HashSet<>();
    private final Map<String, Map<TripPattern, Integer>> tripsByPattern = new HashMap<>();

    private String currentTripId;
    private final List<StopRow> currentStops = new ArrayList<>();

    private record TripRow(String routeId, String direction, String headsign) {
    }

    /** A stop of a trip; its id is {@code null} if the row cannot be read. */
    private record StopRow(long sequence, String stopId) {
    }

    GtfsStops read(byte[] zip) throws IOException {
        requireRows(zip, STOPS_FILE, List.of(STOP_ID), this::addStop);
        requireRows(zip, TRIPS_FILE, List.of(TRIP_ID, ROUTE_ID), this::addTrip);
        requireRows(zip, STOP_TIMES_FILE, List.of(TRIP_ID, STOP_ID, STOP_SEQUENCE), this::addStopTime);
        endCurrentTrip();

        return new GtfsStops(stops, tripsByPattern);
    }

    private static void requireRows(byte[] zip, String fileName, List<String> columns, GtfsZip.TableReader rowReader) throws IOException {
        if (!GtfsZip.readRows(zip, fileName, columns, rowReader)) throw new IOException("the GTFS feed has no " + fileName);
    }

    private void addStop(CsvTable file) {
        try {
            ReportedStop stop = new ReportedStop(
                    file.value(STOP_ID), file.value("parent_station"), file.value("stop_name"),
                    new GeoPoint(Double.parseDouble(file.value("stop_lat")), Double.parseDouble(file.value("stop_lon"))));
            stops.putIfAbsent(stop.externalId(), stop);
        } catch (RuntimeException unusable) {
            // The trips that make it are left out, as the ones with a stop that the file does not have.
        }
    }

    private void addTrip(CsvTable file) {
        trips.putIfAbsent(file.value(TRIP_ID), new TripRow(file.value(ROUTE_ID), file.value("direction_id"), file.value("trip_headsign")));
    }

    private void addStopTime(CsvTable file) throws IOException {
        String tripId = file.value(TRIP_ID);
        if (tripId == null) return;

        if (!tripId.equals(currentTripId)) {
            endCurrentTrip();
            currentTripId = tripId;
        }
        currentStops.add(stopRowOf(file));
    }

    private StopRow stopRowOf(CsvTable file) {
        ReportedStop stop = stops.get(file.value(STOP_ID));
        try {
            return new StopRow(Long.parseLong(file.value(STOP_SEQUENCE)), stop == null ? null : stop.externalId());
        } catch (NumberFormatException unreadable) {
            return new StopRow(0, null);
        }
    }

    private void endCurrentTrip() throws IOException {
        if (currentTripId == null) return;

        if (!endedTripIds.add(currentTripId)) throw new IOException("the hours of the trip " + currentTripId + " are not together");
        TripRow trip = trips.get(currentTripId);
        if (trip != null && currentStops.size() >= MIN_STOPS && currentStops.stream().allMatch(stop -> stop.stopId() != null)) {
            List<String> stopIds = currentStops.stream().sorted(Comparator.comparingLong(StopRow::sequence)).map(StopRow::stopId).toList();
            tripsByPattern.computeIfAbsent(trip.routeId(), route -> new LinkedHashMap<>())
                    .merge(new TripPattern(trip.direction(), trip.headsign(), stopIds), 1, Integer::sum);
        }
        currentStops.clear();
    }
}
