package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic;

import es.codeurjc.students.trainfyre.ingest.domain.GeoPoint;
import es.codeurjc.students.trainfyre.ingest.domain.LineName;
import es.codeurjc.students.trainfyre.ingest.domain.LineStops;
import es.codeurjc.students.trainfyre.ingest.domain.ReportedLine;
import es.codeurjc.students.trainfyre.ingest.domain.ReportedStop;
import es.codeurjc.students.trainfyre.ingest.domain.StopSequence;
import es.codeurjc.students.trainfyre.ingest.domain.TransportMode;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticFixtures.zip;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GtfsStopsTest {

    private static final String STOPS = """
            stop_id,stop_name,stop_lat,stop_lon,parent_station
            A,Alfa,40.1,-3.1,S1
            B,Bravo,40.2,-3.2,
            C,Charlie,40.3,-3.3,
            D,Delta,40.4,-3.4,
            E,Echo,40.5,-3.5,
            NO_PLACE,Nowhere,,,
            UNUSED,Unused,40.6,-3.6,
            """;

    private final StringBuilder trips = new StringBuilder("route_id,trip_id,direction_id,trip_headsign\n");
    private final StringBuilder stopTimes = new StringBuilder("trip_id,stop_id,stop_sequence\n");
    private int tripCount;

    /** Adds as many trips of the route as {@code times}, each with the stops, one letter for each one. */
    private void trips(int times, String routeId, String direction, String headsign, String stops) {
        for (int i = 0; i < times; i++) {
            String tripId = "T" + ++tripCount;
            trips.append(String.join(",", routeId, tripId, direction, headsign)).append('\n');
            String[] stopIds = stops.split("");
            for (int stop = 0; stop < stopIds.length; stop++) {
                stopTimes.append(String.join(",", tripId, stopIds[stop], String.valueOf(stop + 1))).append('\n');
            }
        }
    }

    private GtfsStops read() throws IOException {
        return GtfsStops.read(zip(files()));
    }

    private Map<String, String> files() {
        Map<String, String> files = new LinkedHashMap<>();
        files.put("stop_times.txt", stopTimes.toString());
        files.put("stops.txt", STOPS);
        files.put("trips.txt", trips.toString());
        return files;
    }

    private static StopSequence sequence(String headsign, String stops) {
        return new StopSequence(headsign, Arrays.asList(stops.split("")));
    }

    @Test
    void shouldTakeTheMostFrequentRouteOfEachDirectionAndHeadsign() throws IOException {
        trips(1, "R1", "0", "Delta", "ABD");
        trips(2, "R1", "0", "Delta", "ABCD");
        trips(1, "R1", "0", "Echo", "ABE");
        trips(3, "R1", "1", "Alfa", "DCBA");

        assertThat(read().of(List.of("R1")).sequences())
                .containsExactly(sequence("Delta", "ABCD"), sequence("Echo", "ABE"), sequence("Alfa", "DCBA"));
    }

    @Test
    void shouldTakeTheLongestRouteWhenTwoAreAsFrequent() throws IOException {
        trips(2, "R1", "0", "", "AB");
        trips(2, "R1", "0", "", "ABCD");

        assertThat(read().of(List.of("R1")).sequences()).containsExactly(sequence(null, "ABCD"));
    }

    @Test
    void shouldTakeOneRouteForEachWayWhenTheProviderDoesNotGiveTheDirection() throws IOException {
        trips(3, "R1", "", "", "ABCD");
        trips(1, "R1", "", "CIVIS", "AD");
        trips(1, "R2", "", "", "DA");
        trips(2, "R2", "", "CIVIS", "DCBA");

        assertThat(read().of(List.of("R1", "R2")).sequences()).containsExactly(sequence(null, "ABCD"), sequence(null, "DCBA"));
    }

    @Test
    void shouldReturnThroughTheSameStopsWhenTheProviderDoesNotGiveTheDirectionAndATripDoes() throws IOException {
        trips(5, "R1", "", "", "ABCD");
        trips(3, "R1", "", "", "ECBA");
        trips(1, "R1", "", "", "DCBA");

        assertThat(read().of(List.of("R1")).sequences()).containsExactly(sequence(null, "ABCD"), sequence(null, "DCBA"));
    }

    @Test
    void shouldReturnThroughTheMostFrequentRouteWhenNoTripMakesTheSameStopsBack() throws IOException {
        trips(5, "R1", "", "", "ABCD");
        trips(3, "R1", "", "", "ECBA");
        trips(1, "R1", "", "", "DBA");

        assertThat(read().of(List.of("R1")).sequences()).containsExactly(sequence(null, "ABCD"), sequence(null, "ECBA"));
    }

    @Test
    void shouldKeepTheMostFrequentRouteOfEachDirectionThatTheProviderGives() throws IOException {
        trips(5, "R1", "0", "", "ABCD");
        trips(3, "R1", "1", "", "ECBA");
        trips(1, "R1", "1", "", "DCBA");

        assertThat(read().of(List.of("R1")).sequences()).containsExactly(sequence(null, "ABCD"), sequence(null, "ECBA"));
    }

    @Test
    void shouldTellTheWayOfACircularLine() throws IOException {
        trips(2, "R1", "", "", "ABCDA");
        trips(1, "R1", "", "", "BCDAB");
        trips(1, "R1", "", "", "ADCBA");

        assertThat(read().of(List.of("R1")).sequences()).containsExactly(sequence(null, "ABCDA"), sequence(null, "ADCBA"));
    }

    @Test
    void shouldHaveOnlyOneRouteWhenEveryTripGoesTheSameWay() throws IOException {
        trips(2, "R1", "", "", "ABC");
        trips(1, "R1", "", "", "BCD");

        assertThat(read().of(List.of("R1")).sequences()).containsExactly(sequence(null, "ABC"));
    }

    @Test
    void shouldHaveAllTheStopsOfTheLineWithTheOnesOfTheMainRoutesFirst() throws IOException {
        trips(1, "R1", "0", "", "AEB");
        trips(2, "R1", "0", "", "ABCDA");

        assertThat(read().of(List.of("R1")).stopExternalIds()).containsExactly("A", "B", "C", "D", "E");
    }

    @Test
    void shouldReadTheStopsOfATripByTheirSequence() throws IOException {
        trips.append("R1,T1,,\n");
        stopTimes.append("T1,C,10\nT1,A,2\nT1,B,9\n");

        assertThat(read().of(List.of("R1")).sequences()).containsExactly(sequence(null, "ABC"));
    }

    @Test
    void shouldLeaveOutATripWithAStopThatCannotBeReadBecauseItWouldSkipIt() throws IOException {
        trips.append("R1,T1,,\nR1,T2,,\nR1,T3,,\nR1,T4,,\nR1,T5,,\n");
        stopTimes.append("T1,A,1\nT1,NO_PLACE,2\nT1,C,3\n");
        stopTimes.append("T2,A,1\nT2,UNKNOWN,2\n");
        stopTimes.append("T3,A,one\nT3,B,2\nT3,C,3\n");
        stopTimes.append("T4,A,1\n");
        stopTimes.append("T5,A,1\nT5,B,2\n");

        assertThat(read().of(List.of("R1"))).isEqualTo(new LineStops(List.of(sequence(null, "AB")), List.of("A", "B")));
    }

    @Test
    void shouldLeaveOutATripThatIsNotInTheFileOfTheTrips() throws IOException {
        trips(1, "R1", "0", "", "AB");
        stopTimes.append("T9,A,1\nT9,C,2\n");

        assertThat(read().of(List.of("R1")).stopExternalIds()).containsExactly("A", "B");
    }

    @Test
    void shouldHaveNoStopsForARouteWithoutTrips() throws IOException {
        trips(1, "R1", "0", "", "AB");

        assertThat(read().of(List.of("R2"))).isNull();
        assertThat(GtfsStops.none().of(List.of("R1"))).isNull();
    }

    @Test
    void shouldGiveOnceEachStopOfTheLinesOfAMap() throws IOException {
        trips(1, "R1", "0", "", "AB");
        trips(1, "R2", "0", "", "BC");
        trips(1, "R3", "0", "", "DE");
        GtfsStops stops = read();

        assertThat(stops.stopsOf(List.of(line("R1", stops), line("R2", stops), line("R4", stops)))).containsExactly(
                new ReportedStop("A", "S1", "Alfa", new GeoPoint(40.1, -3.1)),
                new ReportedStop("B", null, "Bravo", new GeoPoint(40.2, -3.2)),
                new ReportedStop("C", null, "Charlie", new GeoPoint(40.3, -3.3)));
    }

    private static ReportedLine line(String routeId, GtfsStops stops) {
        return new ReportedLine(routeId, new LineName(routeId, null), TransportMode.RAIL, null, null, stops.of(List.of(routeId)));
    }

    @Test
    void shouldRejectAFeedWithoutOneOfItsFiles() {
        for (String missing : List.of("stops.txt", "trips.txt", "stop_times.txt")) {
            Map<String, String> files = files();
            files.remove(missing);

            assertThatThrownBy(() -> GtfsStops.read(zip(files))).isInstanceOf(IOException.class).hasMessageContaining(missing);
        }
    }

    @Test
    void shouldRejectAFileWhoseTripsAreNotTogetherBecauseTheyWouldBeReadAsTwo() {
        trips.append("R1,T1,,\nR1,T2,,\n");
        stopTimes.append("T1,A,1\nT1,B,2\nT2,A,1\nT2,B,2\nT1,C,3\nT1,D,4\n");

        assertThatThrownBy(this::read).isInstanceOf(IOException.class).hasMessageContaining("T1");
    }

    @Test
    void shouldWriteTheNamesOfTheStopsAndTheHeadsignsThatThereAreByTheRuleAndLeaveTheRest() {
        ReportedStop first = new ReportedStop("A", "S1", "alfa", new GeoPoint(40.1, -3.1));
        ReportedStop second = new ReportedStop("B", null, "bravo", new GeoPoint(40.2, -3.2));
        Map<TripPattern, Integer> trips = Map.of(
                new TripPattern("0", "bravo", List.of("A", "B")), 3, new TripPattern("1", null, List.of("B", "A")), 2);

        GtfsStops named = new GtfsStops(Map.of("A", first, "B", second), Map.of("1", trips)).named(String::toUpperCase);

        assertThat(named).isEqualTo(new GtfsStops(
                Map.of("A", new ReportedStop("A", "S1", "ALFA", first.location()), "B", new ReportedStop("B", null, "BRAVO", second.location())),
                Map.of("1", Map.of(new TripPattern("0", "BRAVO", List.of("A", "B")), 3, new TripPattern("1", null, List.of("B", "A")), 2))));
    }
}
