package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic;

import es.codeurjc.students.trainfyre.ingest.domain.LineStops;
import es.codeurjc.students.trainfyre.ingest.domain.ReportedLine;
import es.codeurjc.students.trainfyre.ingest.domain.ReportedStop;
import es.codeurjc.students.trainfyre.ingest.domain.StopSequence;

import java.io.IOException;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BinaryOperator;
import java.util.stream.Collectors;

/**
 * Where the routes of a GTFS static feed stop, from all the trips of the feed whatever the day they run.
 * <p>
 * The main sequences of a line are the ones that most of its trips make for each direction and headsign or, if there are
 * several, the longest of them. If the feed does not give the direction, there are two at most: the most frequent one and
 * the most frequent of the trips that make its stops in the opposite order.
 *
 * @param stops the stops by id
 * @param tripsByPattern how many trips each route has with each pattern, by route id
 */
public record GtfsStops(Map<String, ReportedStop> stops, Map<String, Map<TripPattern, Integer>> tripsByPattern) {

    private static final Comparator<Map.Entry<TripPattern, Integer>> BY_TRIPS_AND_LENGTH = Map.Entry.<TripPattern, Integer>comparingByValue()
            .thenComparing(pattern -> pattern.getKey().stopIds().size());

    /** The stops of a feed that does not give them. */
    public static GtfsStops none() {
        return new GtfsStops(Map.of(), Map.of());
    }

    /**
     * @throws IOException if the zip has no stops, trips or hours, or the hours of a trip are not together
     */
    static GtfsStops read(byte[] zip) throws IOException {
        return new GtfsStopsReader().read(zip);
    }

    /** The stops of the line that is made of these routes, or {@code null} if they have no trips. */
    public LineStops of(Collection<String> routeIds) {
        Map<TripPattern, Integer> patterns = new LinkedHashMap<>();
        routeIds.forEach(routeId -> tripsByPattern.getOrDefault(routeId, Map.of())
                .forEach((pattern, trips) -> patterns.merge(pattern, trips, Integer::sum)));
        if (patterns.isEmpty()) return null;

        List<StopSequence> sequences = mainSequencesOf(patterns);
        Set<String> stopIds = new LinkedHashSet<>();
        sequences.forEach(sequence -> stopIds.addAll(sequence.stopExternalIds()));
        patterns.keySet().forEach(pattern -> stopIds.addAll(pattern.stopIds()));

        return new LineStops(sequences, List.copyOf(stopIds));
    }

    /** The stops of all the lines, without repeating the ones that they share. */
    public List<ReportedStop> stopsOf(Collection<ReportedLine> lines) {
        return lines.stream()
                .map(ReportedLine::stops)
                .filter(Objects::nonNull)
                .flatMap(line -> line.stopExternalIds().stream())
                .distinct()
                .map(stops::get)
                .toList();
    }

    private static List<StopSequence> mainSequencesOf(Map<TripPattern, Integer> patterns) {
        TripPattern main = patterns.entrySet().stream().reduce(mostFrequent()).orElseThrow().getKey();

        return patterns.entrySet().stream()
                .collect(Collectors.groupingBy(pattern -> wayOf(pattern.getKey(), main), LinkedHashMap::new, Collectors.reducing(mostFrequent())))
                .entrySet().stream()
                .map(way -> new StopSequence(way.getKey().headsign(), way.getValue().orElseThrow().getKey().stopIds()))
                .toList();
    }

    private static BinaryOperator<Map.Entry<TripPattern, Integer>> mostFrequent() {
        return BinaryOperator.maxBy(BY_TRIPS_AND_LENGTH);
    }

    /** Each of the ways in which a line runs, which has its own main sequence. */
    private record Way(String direction, String headsign, boolean opposite) {
    }

    /** Without a direction, the headsign does not say the way either: Renfe writes there the kind of train. */
    private static Way wayOf(TripPattern pattern, TripPattern main) {
        return pattern.direction() == null
                ? new Way(null, null, pattern.isOppositeTo(main))
                : new Way(pattern.direction(), pattern.headsign(), false);
    }
}
