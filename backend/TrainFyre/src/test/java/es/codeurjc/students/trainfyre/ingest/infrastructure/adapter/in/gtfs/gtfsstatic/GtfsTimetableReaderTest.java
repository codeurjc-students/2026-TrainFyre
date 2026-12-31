package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic;

import es.codeurjc.students.trainfyre.ingest.domain.MapDescription;
import es.codeurjc.students.trainfyre.ingest.domain.NetworkMapReported;
import es.codeurjc.students.trainfyre.ingest.domain.ReportedLine;
import es.codeurjc.students.trainfyre.ingest.domain.ScheduledCall;
import es.codeurjc.students.trainfyre.ingest.domain.ScheduledTrip;
import es.codeurjc.students.trainfyre.ingest.domain.TimetableReported;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.ingest.NetworkMapReportedTestBuilder.aLine;
import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticFixtures.zip;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

/** The routes of these feeds are named {@code <map>-<line>-<variant>}. */
class GtfsTimetableReaderTest {

    private static final String PROVIDER = "provider";
    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");
    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 28);
    private static final LocalDate TUESDAY = MONDAY.plusDays(1);
    private static final Instant IMPORTED_AT = Instant.parse("2026-12-28T09:00:00Z");
    private static final String TRIPS_HEADER = "route_id,service_id,trip_id,trip_headsign\n";
    private static final String STOP_TIMES_HEADER = "trip_id,arrival_time,departure_time,stop_id,stop_sequence\n";

    private static final GtfsTimetableMapping MAPPING = new StubMapping(true, true);

    private record StubMapping(boolean keepsTripIds, boolean keepsDetail) implements GtfsTimetableMapping {

        @Override
        public String provider() {
            return PROVIDER;
        }

        @Override
        public Optional<MapLine> lineOf(String routeId) {
            String[] parts = routeId.split("-");
            return parts.length < 2 ? Optional.empty() : Optional.of(new MapLine(parts[0], parts[1]));
        }
    }

    private final Map<String, String> files = new HashMap<>();

    @BeforeEach
    void aFeedWithOneTripOnMonday() {
        files.put("calendar_dates.txt", "service_id,date,exception_type\nMON,20261228,1\nTUE,20261229,1\n");
        files.put("trips.txt", TRIPS_HEADER + "10-C5-1,MON,T1,Humanes\n");
        files.put("stop_times.txt", STOP_TIMES_HEADER + "T1,08:10:00,08:11:00,A,1\nT1,09:00:00,09:00:00,B,2\n");
    }

    private static NetworkMapReported aMap(String externalId, String... lines) {
        List<ReportedLine> reported = Arrays.stream(lines).map(line -> aLine(line, line, line)).toList();

        return new NetworkMapReported(PROVIDER, externalId, new MapDescription(externalId, MADRID, null, null), reported);
    }

    private List<TimetableReported> read(NetworkMapReported... maps) throws IOException {
        return read(IMPORTED_AT, maps);
    }

    private List<TimetableReported> read(Instant importedAt, NetworkMapReported... maps) throws IOException {
        return new GtfsTimetableReader(MAPPING, List.of(maps), importedAt).read(zip(files)).reports().toList();
    }

    private void addTrip(String route, String service, String trip, String... stopTimes) {
        files.merge("trips.txt", route + "," + service + "," + trip + ",\n", String::concat);
        for (String stopTime : stopTimes) files.merge("stop_times.txt", trip + "," + stopTime + "\n", String::concat);
    }

    private static List<String> tripsOf(TimetableReported report) {
        return report.trips().stream().map(ScheduledTrip::externalId).toList();
    }

    @Test
    void shouldReportTheTripsOfALineOnADayWithTheirHoursAsInstants() throws IOException {
        Instant arrival = Instant.parse("2026-12-28T08:00:00Z");

        assertThat(read(aMap("10", "C5"))).containsExactly(new TimetableReported(PROVIDER, "10", "C5", MONDAY, MADRID, IMPORTED_AT, List.of(
                new ScheduledTrip("T1", "Humanes", List.of(
                        new ScheduledCall("A", Instant.parse("2026-12-28T07:10:00Z"), Instant.parse("2026-12-28T07:11:00Z")),
                        new ScheduledCall("B", arrival, arrival)))), true));
    }

    @Test
    void shouldReportTodayAndTheNextSevenDaysInTheTimeZoneOfTheMap() throws IOException {
        files.put("calendar.txt", "service_id,monday,tuesday,wednesday,thursday,friday,saturday,sunday,start_date,end_date\n"
                + "DAILY,1,1,1,1,1,1,1,20261201,20270131\n");
        addTrip("10-C5-1", "DAILY", "T2", "10:00:00,10:00:00,A,1", "11:00:00,11:00:00,B,2");
        Instant alreadyMondayInMadrid = Instant.parse("2026-12-27T23:30:00Z");

        assertThat(read(alreadyMondayInMadrid, aMap("10", "C5"))).extracting(TimetableReported::serviceDate)
                .containsExactlyElementsOf(MONDAY.datesUntil(MONDAY.plusDays(8)).toList());
    }

    @Test
    void shouldPutTheStopsInTheOrderOfTheirSequenceAlthoughTheRowsAreMixed() throws IOException {
        addTrip("10-C5-1", "MON", "T2", "10:20:00,10:20:00,C,10");
        files.merge("stop_times.txt", "T3,12:00:00,12:00:00,A,1\nT2,10:10:00,10:10:00,B,9\n", String::concat);

        ScheduledTrip trip = read(aMap("10", "C5")).getFirst().trips().getLast();

        assertThat(trip.externalId()).isEqualTo("T2");
        assertThat(trip.calls()).extracting(ScheduledCall::stopExternalId).containsExactly("B", "C");
    }

    @Test
    void shouldJoinTheTripsOfEveryRouteOfALine() throws IOException {
        addTrip("10-C5-2", "MON", "T2", "10:00:00,10:00:00,B,1", "11:00:00,11:00:00,A,2");

        assertThat(read(aMap("10", "C5"))).singleElement().satisfies(report -> assertThat(tripsOf(report)).containsExactly("T1", "T2"));
    }

    @Test
    void shouldLeaveOutTheTripsOfRoutesThatAreNotALineOfTheMaps() throws IOException {
        addTrip("10-BUS-1", "MON", "T2", "10:00:00,10:00:00,A,1", "11:00:00,11:00:00,B,2");
        addTrip("unknown", "MON", "T3", "10:00:00,10:00:00,A,1", "11:00:00,11:00:00,B,2");

        assertThat(read(aMap("10", "C5"))).singleElement().satisfies(report -> assertThat(tripsOf(report)).containsExactly("T1"));
    }

    @Test
    void shouldNameTheTripsByTheirLineDirectionAndDepartureWhenTheProviderChangesTheirIds() throws IOException {
        files.put("trips.txt", "route_id,service_id,trip_id,direction_id\n10-C5-1,MON,T1,0\n10-C5-1,MON,T2,1\n10-C5-1,MON,T3,0\n"
                + "10-C5-1,MON,REINFORCEMENT,0\n10-C5-1,TUE,T5,0\n");
        files.put("stop_times.txt", STOP_TIMES_HEADER
                + "T1,08:10:00,08:11:00,A,1\nT1,09:00:00,09:00:00,B,2\n"
                + "T2,08:11:00,08:11:00,B,1\nT2,09:00:00,09:00:00,A,2\n"
                + "T3,25:05:00,25:05:00,A,1\nT3,25:30:00,25:30:00,B,2\n"
                + "REINFORCEMENT,08:11:00,08:11:00,A,1\nREINFORCEMENT,09:00:00,09:00:00,B,2\n"
                + "T5,08:11:00,08:11:00,A,1\nT5,09:00:00,09:00:00,B,2\n");

        List<TimetableReported> reports = new GtfsTimetableReader(new StubMapping(false, true), List.of(aMap("10", "C5")), IMPORTED_AT)
                .read(zip(files)).reports().toList();

        assertThat(reports).extracting(GtfsTimetableReaderTest::tripsOf).containsExactly(
                List.of("C5-0-08:11", "C5-1-08:11", "C5-0-25:05", "C5-0-08:11-2"), List.of("C5-0-08:11"));
    }

    static Stream<Arguments> shouldReportOnceTheTripsThatAreTheSameWhenTheProviderChangesTheirIds() {
        return Stream.of(
                Arguments.of("equal in all", "0,Humanes", "08:10:00,08:11:00,A,1", "09:00:00,09:00:00,B,2", 1),
                Arguments.of("another direction", "1,Humanes", "08:10:00,08:11:00,A,1", "09:00:00,09:00:00,B,2", 2),
                Arguments.of("another headsign", "0,Atocha", "08:10:00,08:11:00,A,1", "09:00:00,09:00:00,B,2", 2),
                Arguments.of("another last stop", "0,Humanes", "08:10:00,08:11:00,A,1", "09:00:00,09:00:00,C,2", 2),
                Arguments.of("another hour at the last stop", "0,Humanes", "08:10:00,08:11:00,A,1", "09:01:00,09:01:00,B,2", 2));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource
    void shouldReportOnceTheTripsThatAreTheSameWhenTheProviderChangesTheirIds(
            String scenario, String directionAndHeadsign, String firstStop, String lastStop, int expected) throws IOException {
        twoServicesOnMonday(directionAndHeadsign, firstStop, lastStop);

        List<TimetableReported> reports = new GtfsTimetableReader(new StubMapping(false, true), List.of(aMap("10", "C5")), IMPORTED_AT)
                .read(zip(files)).reports().toList();

        assertThat(reports).singleElement().satisfies(report -> assertThat(report.trips()).hasSize(expected));
    }

    @Test
    void shouldReportEveryTripWhenTheProviderKeepsTheirIds() throws IOException {
        twoServicesOnMonday("0,Humanes", "08:10:00,08:11:00,A,1", "09:00:00,09:00:00,B,2");

        assertThat(read(aMap("10", "C5"))).singleElement().satisfies(report -> assertThat(tripsOf(report)).containsExactly("T1", "T2"));
    }

    private void twoServicesOnMonday(String directionAndHeadsign, String firstStop, String lastStop) {
        files.put("calendar_dates.txt", "service_id,date,exception_type\nMON,20261228,1\nHOLIDAY,20261228,1\n");
        files.put("trips.txt", "route_id,service_id,trip_id,direction_id,trip_headsign\n10-C5-1,MON,T1,0,Humanes\n"
                + "10-C5-1,HOLIDAY,T2," + directionAndHeadsign + "\n");
        files.merge("stop_times.txt", "T2," + firstStop + "\nT2," + lastStop + "\n", String::concat);
    }

    @Test
    void shouldTellThatTheDetailIsNotKeptWhenItsStrategySaysSo() throws IOException {
        List<TimetableReported> reports = new GtfsTimetableReader(new StubMapping(true, false), List.of(aMap("10", "C5")), IMPORTED_AT)
                .read(zip(files)).reports().toList();

        assertThat(reports).extracting(TimetableReported::detailKept).containsExactly(false);
    }

    @Test
    void shouldReportALineWithoutTripsOnADayThatItsMapHasService() throws IOException {
        List<TimetableReported> reports = read(aMap("10", "C5", "C9"));

        assertThat(reports).extracting(TimetableReported::lineExternalId).containsExactly("C5", "C9");
        assertThat(reports.getLast().trips()).isEmpty();
    }

    @Test
    void shouldNotReportADayWithoutAnyTripOfTheMapBecauseTheFeedMayNotReachIt() throws IOException {
        addTrip("20-C1-1", "TUE", "T2", "10:00:00,10:00:00,A,1", "11:00:00,11:00:00,B,2");

        assertThat(read(aMap("10", "C5"), aMap("20", "C1")))
                .extracting(TimetableReported::mapExternalId, TimetableReported::serviceDate)
                .containsExactly(tuple("10", MONDAY), tuple("20", TUESDAY));
    }

    @Test
    void shouldNotReportADayOnWhichLessThanHalfOfTheLinesOfTheMapHaveTrips() throws IOException {
        addTrip("10-C9-1", "TUE", "T2", "10:00:00,10:00:00,A,1", "11:00:00,11:00:00,B,2");
        addTrip("10-C5-1", "TUE", "T3", "10:00:00,10:00:00,A,1", "11:00:00,11:00:00,B,2");

        assertThat(read(aMap("10", "C5", "C9", "C4", "C3")))
                .extracting(TimetableReported::serviceDate, TimetableReported::lineExternalId)
                .containsExactly(tuple(TUESDAY, "C5"), tuple(TUESDAY, "C9"), tuple(TUESDAY, "C4"), tuple(TUESDAY, "C3"));
    }

    static Stream<Arguments> daysWithTrips() {
        return Stream.of(
                Arguments.of("every day until the end of the calendar", "20261228 20261229", true),
                Arguments.of("today is missing", "20261229 20261230", false),
                Arguments.of("a day in the middle is missing", "20261228 20261230", false),
                Arguments.of("the calendar has expired", "20261227", false),
                Arguments.of("it starts after the days that are read", "20270201", false));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("daysWithTrips")
    void shouldBeCompleteWhenOnlyTheDaysAfterTheEndOfTheCalendarHaveNoTrips(String scenario, String days, boolean complete) throws IOException {
        files.put("calendar_dates.txt", Arrays.stream(days.split(" "))
                .map(day -> "MON," + day + ",1\n")
                .collect(Collectors.joining("", "service_id,date,exception_type\n", "")));

        assertThat(new GtfsTimetableReader(MAPPING, List.of(aMap("10", "C5")), IMPORTED_AT).read(zip(files)).complete()).isEqualTo(complete);
    }

    @Test
    void shouldNotBeCompleteWithoutAnyTrip() throws IOException {
        files.put("trips.txt", TRIPS_HEADER);

        assertThat(new GtfsTimetableReader(MAPPING, List.of(aMap("10", "C5")), IMPORTED_AT).read(zip(files)).complete()).isFalse();
    }

    @Test
    void shouldReportNothingWhenTheCalendarHasExpired() throws IOException {
        assertThat(read(Instant.parse("2027-06-01T09:00:00Z"), aMap("10", "C5"))).isEmpty();
    }

    static Stream<Arguments> tripsThatCannotBeUsed() {
        return Stream.of(
                Arguments.of("without stops", new String[]{}),
                Arguments.of("with only one stop", new String[]{"10:00:00,10:12:00,A,1"}),
                Arguments.of("that goes back in time", new String[]{"10:00:00,10:00:00,A,1", "09:00:00,09:00:00,B,2"}),
                Arguments.of("with an hour that cannot be read", new String[]{"10:00:00,10:00:00,A,1", ",,B,2", "11:00:00,11:00:00,C,3"}),
                Arguments.of("with a stop without id", new String[]{"10:00:00,10:00:00,A,1", "11:00:00,11:00:00,,2"}));
    }

    @ParameterizedTest(name = "a trip {0}")
    @MethodSource("tripsThatCannotBeUsed")
    void shouldLeaveOutOnlyTheTripThatCannotBeUsed(String scenario, String[] stopTimes) throws IOException {
        addTrip("10-C5-1", "MON", "T2", stopTimes);

        assertThat(read(aMap("10", "C5"))).singleElement().satisfies(report -> assertThat(tripsOf(report)).containsExactly("T1"));
    }

    static Stream<Arguments> incompleteFeeds() {
        return Stream.of(
                Arguments.of("no trips file", "trips.txt", null),
                Arguments.of("trips without service", "trips.txt", "route_id,trip_id\n10-C5-1,T1\n"),
                Arguments.of("no hours file", "stop_times.txt", null),
                Arguments.of("hours without departure", "stop_times.txt", "trip_id,arrival_time,stop_id,stop_sequence\nT1,08:10:00,A,1\n"),
                Arguments.of("no hours for any trip", "stop_times.txt", STOP_TIMES_HEADER));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("incompleteFeeds")
    void shouldFailInsteadOfSayingThatThereIsNoService(String scenario, String fileName, String content) {
        files.remove(fileName);
        if (content != null) files.put(fileName, content);

        assertThatThrownBy(() -> read(aMap("10", "C5"))).isInstanceOf(IOException.class);
    }
}
