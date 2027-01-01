package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt;

import com.google.transit.realtime.GtfsRealtime.FeedEntity;
import com.google.transit.realtime.GtfsRealtime.TripUpdate.StopTimeUpdate;
import com.google.transit.realtime.GtfsRealtime.VehiclePosition.VehicleStopStatus;
import es.codeurjc.students.trainfyre.ingest.application.port.in.ArchiveFeedUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.NoteSourceReadingUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportSourceReadUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportTripsUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.command.ArchiveFeedCommand;
import es.codeurjc.students.trainfyre.ingest.application.port.in.command.NoteSourceReadingCommand;
import es.codeurjc.students.trainfyre.ingest.domain.GeoPoint;
import es.codeurjc.students.trainfyre.ingest.domain.SourceKind;
import es.codeurjc.students.trainfyre.ingest.domain.SourceRead;
import es.codeurjc.students.trainfyre.ingest.domain.StopForecast;
import es.codeurjc.students.trainfyre.ingest.domain.TripForecast;
import es.codeurjc.students.trainfyre.ingest.domain.TripPosition;
import es.codeurjc.students.trainfyre.ingest.domain.TripReport;
import es.codeurjc.students.trainfyre.ingest.domain.TripsReported;
import es.codeurjc.students.trainfyre.ingest.domain.VehicleStatus;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedKind;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedReading;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedSource;
import es.codeurjc.students.trainfyre.ingest.domain.status.SourceError;
import es.codeurjc.students.trainfyre.ingest.domain.status.SourceReading;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.SourceStatusNoter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.springframework.context.annotation.Profile;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.GtfsFeedFixtures.EMPTY_FEED;
import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.GtfsFeedFixtures.alert;
import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.GtfsFeedFixtures.arrivalAt;
import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.GtfsFeedFixtures.feed;
import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.GtfsFeedFixtures.feedAt;
import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.GtfsFeedFixtures.forecast;
import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.GtfsFeedFixtures.position;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class GtfsRealtimeTripsPollerTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-27T16:22:25Z"), ZoneOffset.UTC);
    private static final Instant A_WHILE_AGO = CLOCK.instant().minusSeconds(8);
    private static final long EXPECTED = 1798398420L;
    private static final byte[] POSITIONS = EMPTY_FEED;
    private static final byte[] FORECASTS = feed(alert("A1", 1796127120L, "Any entity", "route-1"));
    private static final StubMapping FIRST = new StubMapping("first");
    private static final StubMapping SECOND = new StubMapping("second");

    private record StubMapping(String provider) implements GtfsTripMapping {

        @Override
        public URI positionsUri() {
            return URI.create("http://" + provider + ".test/positions.pb");
        }

        @Override
        public URI forecastsUri() {
            return URI.create("http://" + provider + ".test/forecasts.pb");
        }

        /** The first letter of the trip. */
        @Override
        public Optional<String> mapOf(String tripId) {
            return Optional.of(tripId.substring(0, 1));
        }

        @Override
        public VehicleStatus statusInTransit() {
            return VehicleStatus.IN_TRANSIT;
        }

        @Override
        public Optional<String> platformIn(String vehicleLabel) {
            return Optional.empty();
        }

        @Override
        public boolean isStop(String stopId) {
            return true;
        }
    }

    private final ArchiveFeedUseCase archive = mock(ArchiveFeedUseCase.class);
    private final ReportTripsUseCase trips = mock(ReportTripsUseCase.class);
    private final ReportSourceReadUseCase sources = mock(ReportSourceReadUseCase.class);
    private final NoteSourceReadingUseCase status = mock(NoteSourceReadingUseCase.class);

    private void poll(Map<URI, byte[]> feeds, GtfsTripMapping... mappings) {
        pollerOver(feeds, mappings).poll();
    }

    private GtfsRealtimeTripsPoller pollerOver(Map<URI, byte[]> feeds, GtfsTripMapping... mappings) {
        return new GtfsRealtimeTripsPoller(archive, trips, sources, (uri, timeout) -> {
            byte[] bytes = feeds.get(uri);
            if (bytes == null) throw new IOException("connection refused: " + uri);
            return bytes;
        }, List.of(mappings), new SourceStatusNoter(status, CLOCK), CLOCK);
    }

    private static byte[] positionsAt(Instant hour, String... tripIds) {
        return feedAt(hour.getEpochSecond(), Arrays.stream(tripIds)
                .map(tripId -> position(tripId, VehicleStopStatus.STOPPED_AT, "stop", "")).toArray(FeedEntity[]::new));
    }

    private static TripsReported tripsOfTheFirst(String map, Instant observedAt, String... tripIds) {
        return new TripsReported("first", map, observedAt, Arrays.stream(tripIds)
                .<TripReport>map(tripId -> new TripPosition(tripId, VehicleStatus.STOPPED, "stop", new GeoPoint(37.5, -5.25), null)).toList());
    }

    private List<ArchiveFeedCommand> archived() {
        ArgumentCaptor<ArchiveFeedCommand> captor = ArgumentCaptor.forClass(ArchiveFeedCommand.class);
        verify(archive, atLeast(0)).execute(captor.capture());
        return captor.getAllValues();
    }

    private static FeedReading reading(String provider, FeedKind kind) {
        return new FeedReading(new FeedSource(provider, kind), CLOCK.instant());
    }

    @Test
    void shouldKeepThePositionsAndTheForecastsOfAProviderAsItSentThem() {
        poll(Map.of(FIRST.positionsUri(), POSITIONS, FIRST.forecastsUri(), FORECASTS), FIRST);

        assertThat(archived()).extracting(ArchiveFeedCommand::getReading)
                .containsExactly(reading("first", FeedKind.VEHICLE_POSITIONS), reading("first", FeedKind.TRIP_UPDATES));
        assertThat(archived()).extracting(ArchiveFeedCommand::getContent).containsExactly(POSITIONS, FORECASTS);
    }

    @Test
    void shouldKeepTheOtherFeedsWhenOneCannotBeRead() {
        poll(Map.of(FIRST.forecastsUri(), FORECASTS, SECOND.positionsUri(), POSITIONS), FIRST, SECOND);

        assertThat(archived()).extracting(ArchiveFeedCommand::getReading)
                .containsExactly(reading("first", FeedKind.TRIP_UPDATES), reading("second", FeedKind.VEHICLE_POSITIONS));
    }

    @Test
    void shouldNotKeepWhatIsNotAFeed() {
        byte[] page = "<html>Under maintenance</html>".getBytes(StandardCharsets.UTF_8);

        poll(Map.of(FIRST.positionsUri(), page, FIRST.forecastsUri(), new byte[0]), FIRST);

        assertThat(archived()).isEmpty();
    }

    @Test
    void shouldGoOnWithTheOtherFeedsWhenOneCannotBeKept() {
        when(archive.execute(any())).thenThrow(new IllegalStateException("the storage is down"));

        poll(Map.of(FIRST.positionsUri(), POSITIONS, FIRST.forecastsUri(), FORECASTS), FIRST);

        verify(archive, times(2)).execute(any());
    }

    @Test
    void shouldNoteHowTheReadingOfEachFeedEnded() {
        byte[] page = "<html>Under maintenance</html>".getBytes(StandardCharsets.UTF_8);

        poll(Map.of(FIRST.positionsUri(), positionsAt(A_WHILE_AGO, "A1"), SECOND.positionsUri(), page), FIRST, SECOND);

        verify(status).execute(noteOf(FIRST, FeedKind.VEHICLE_POSITIONS, new SourceReading.Good(A_WHILE_AGO, null)));
        verify(status).execute(noteOf(FIRST, FeedKind.TRIP_UPDATES, new SourceReading.Failed(CLOCK.instant(), SourceError.UNREACHABLE)));
        verify(status).execute(noteOf(SECOND, FeedKind.VEHICLE_POSITIONS, new SourceReading.Failed(CLOCK.instant(), SourceError.INVALID)));
    }

    @Test
    void shouldNoteOnceTheHourOfAFeedThatDoesNotAdvance() {
        GtfsRealtimeTripsPoller poller = pollerOver(Map.of(FIRST.positionsUri(), positionsAt(A_WHILE_AGO, "A1")), FIRST);

        poller.poll();
        poller.poll();

        verify(status, times(1)).execute(noteOf(FIRST, FeedKind.VEHICLE_POSITIONS, new SourceReading.Good(A_WHILE_AGO, null)));
    }

    private static NoteSourceReadingCommand noteOf(GtfsTripMapping mapping, FeedKind kind, SourceReading reading) {
        return new NoteSourceReadingCommand(new FeedSource(mapping.provider(), kind), reading);
    }

    @Test
    void shouldReportTheTripsOfEachMapWithTheHourOfTheFeed() {
        poll(Map.of(FIRST.positionsUri(), positionsAt(A_WHILE_AGO, "A1", "B1", "A2")), FIRST);

        verify(trips).execute(tripsOfTheFirst("A", A_WHILE_AGO, "A1", "A2"));
        verify(trips).execute(tripsOfTheFirst("B", A_WHILE_AGO, "B1"));
        verifyNoMoreInteractions(trips);
    }

    @Test
    void shouldReportTheForecastsWithoutNotingThatTheTripsWereReadBecauseTheyAreOnlyAForecast() {
        pollForecasts(arrivalAt("stop", EXPECTED), arrivalAt("stop", EXPECTED));

        assertThat(lastForecast()).containsExactly(expectedAt("stop", EXPECTED));
        verifyNoInteractions(sources);
    }

    /** One reading of the trip A1 every 20 seconds, with one stop in each. */
    private void pollForecasts(StopTimeUpdate.Builder... stops) {
        Map<URI, byte[]> feeds = new HashMap<>();
        GtfsRealtimeTripsPoller poller = pollerOver(feeds, FIRST);
        for (int i = 0; i < stops.length; i++) {
            Instant hour = A_WHILE_AGO.minusSeconds(20L * (stops.length - i));
            feeds.put(FIRST.forecastsUri(), feedAt(hour.getEpochSecond(), forecast("A1", stops[i])));
            poller.poll();
        }
    }

    private List<StopForecast> lastForecast() {
        ArgumentCaptor<TripsReported> captor = ArgumentCaptor.forClass(TripsReported.class);
        verify(trips, atLeast(1)).execute(captor.capture());
        return ((TripForecast) captor.getValue().reports().getFirst()).stops();
    }

    private static StopForecast expectedAt(String stop, long epochSeconds) {
        return new StopForecast(stop, Instant.ofEpochSecond(epochSeconds), false);
    }

    static Stream<Arguments> forecastsOfTwoReadings() {
        return Stream.of(
                Arguments.of("the first time that it is read", new long[]{EXPECTED}, false),
                Arguments.of("five minutes later than in the last reading", new long[]{EXPECTED, EXPECTED + 300}, true),
                Arguments.of("five minutes earlier than in the last reading", new long[]{EXPECTED, EXPECTED - 300}, true),
                Arguments.of("more than five minutes later", new long[]{EXPECTED, EXPECTED + 301}, false),
                Arguments.of("more than five minutes earlier", new long[]{EXPECTED, EXPECTED - 301}, false),
                Arguments.of("right again after a wrong reading", new long[]{EXPECTED, EXPECTED + 7200, EXPECTED}, false),
                Arguments.of("hours later in two readings in a row", new long[]{EXPECTED, EXPECTED + 7200, EXPECTED + 7200}, true));
    }

    @ParameterizedTest(name = "{0}: {2}")
    @MethodSource("forecastsOfTwoReadings")
    void shouldOnlyReportTheHourExpectedAtAStopWhenTwoReadingsInARowAgree(String scenario, long[] hours, boolean reported) {
        pollForecasts(Arrays.stream(hours).mapToObj(hour -> arrivalAt("stop", hour)).toArray(StopTimeUpdate.Builder[]::new));

        assertThat(lastForecast()).isEqualTo(reported ? List.of(expectedAt("stop", hours[hours.length - 1])) : List.of());
    }

    @Test
    void shouldNotTakeTheHourOfAnotherStopAsTheOneOfTheLastReading() {
        pollForecasts(arrivalAt("stop", EXPECTED), arrivalAt("next", EXPECTED));

        assertThat(lastForecast()).isEmpty();
    }

    @Test
    void shouldReportAStopThatIsSkippedOrHasNoHourWithoutWaitingForAnotherReading() {
        StopTimeUpdate.Builder skipped = arrivalAt("stop", EXPECTED).setScheduleRelationship(StopTimeUpdate.ScheduleRelationship.SKIPPED);
        pollForecasts(skipped);
        assertThat(lastForecast()).containsExactly(new StopForecast("stop", Instant.ofEpochSecond(EXPECTED), true));

        pollForecasts(StopTimeUpdate.newBuilder().setStopId("stop"));
        assertThat(lastForecast()).containsExactly(new StopForecast("stop", null, false));
    }

    static Stream<Arguments> hoursThatCannotBeUsed() {
        return Stream.of(
                Arguments.of("absent", Instant.EPOCH),
                Arguments.of("in the future", CLOCK.instant().plusSeconds(60)));
    }

    @ParameterizedTest(name = "when it is {0}")
    @MethodSource("hoursThatCannotBeUsed")
    void shouldUseTheHourOfTheReadingInsteadOfTheOneOfTheFeed(String scenario, Instant hour) {
        poll(Map.of(FIRST.positionsUri(), positionsAt(hour, "A1")), FIRST);

        verify(trips).execute(tripsOfTheFirst("A", CLOCK.instant(), "A1"));
    }

    @Test
    void shouldNotReportAgainAFeedWhoseHourDoesNotAdvance() {
        Map<URI, byte[]> feeds = new HashMap<>(Map.of(FIRST.positionsUri(), positionsAt(A_WHILE_AGO, "A1")));
        GtfsRealtimeTripsPoller poller = pollerOver(feeds, FIRST);

        poller.poll();
        poller.poll();
        feeds.put(FIRST.positionsUri(), positionsAt(A_WHILE_AGO.minusSeconds(20), "A2"));
        poller.poll();

        verify(trips).execute(tripsOfTheFirst("A", A_WHILE_AGO, "A1"));
        verifyNoMoreInteractions(trips);
        verify(sources).execute(any());
    }

    @Test
    void shouldNoteThatTheTripsOfAProviderWereReadWhenThereIsAnyPosition() {
        poll(Map.of(FIRST.positionsUri(), positionsAt(A_WHILE_AGO, "A1"), SECOND.positionsUri(), EMPTY_FEED), FIRST, SECOND);

        verify(sources).execute(new SourceRead("first", SourceKind.TRIPS, A_WHILE_AGO));
        verifyNoMoreInteractions(sources);
    }

    @Test
    void shouldGoOnWithTheOtherMapsAndKeepTheReadingWhenOneCannotBeReported() {
        when(trips.execute(tripsOfTheFirst("A", A_WHILE_AGO, "A1"))).thenThrow(new IllegalStateException("the database is down"));

        poll(Map.of(FIRST.positionsUri(), positionsAt(A_WHILE_AGO, "A1", "B1")), FIRST);

        verify(trips).execute(tripsOfTheFirst("B", A_WHILE_AGO, "B1"));
        assertThat(archived()).hasSize(1);
    }

    @Test
    void shouldReportTheTripsAlthoughTheReadingCannotBeKept() {
        when(archive.execute(any())).thenThrow(new IllegalStateException("the storage is down"));

        poll(Map.of(FIRST.positionsUri(), positionsAt(A_WHILE_AGO, "A1")), FIRST);

        verify(trips).execute(tripsOfTheFirst("A", A_WHILE_AGO, "A1"));
    }

    @Test
    void shouldNotWaitLongForAFeedBecauseTheNextReadingIsNear() {
        List<Duration> timeouts = new ArrayList<>();
        new GtfsRealtimeTripsPoller(archive, trips, sources, (uri, timeout) -> {
            timeouts.add(timeout);
            return POSITIONS;
        }, List.of(FIRST), new SourceStatusNoter(status, CLOCK), CLOCK).poll();

        assertThat(timeouts).containsExactly(Duration.ofSeconds(10), Duration.ofSeconds(10));
    }

    @Test
    void shouldExistOnlyInTheDevAndProdProfiles() {
        assertThat(GtfsRealtimeTripsPoller.class.getAnnotation(Profile.class).value()).containsExactlyInAnyOrder("dev", "prod");
    }
}
