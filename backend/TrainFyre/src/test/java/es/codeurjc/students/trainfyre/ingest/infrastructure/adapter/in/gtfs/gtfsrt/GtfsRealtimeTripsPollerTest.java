package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt;

import es.codeurjc.students.trainfyre.ingest.application.port.in.ArchiveFeedUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.command.ArchiveFeedCommand;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedKind;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedReading;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedSource;
import org.junit.jupiter.api.Test;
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
import java.util.List;
import java.util.Map;

import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.GtfsFeedFixtures.EMPTY_FEED;
import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.GtfsFeedFixtures.alert;
import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.GtfsFeedFixtures.feed;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GtfsRealtimeTripsPollerTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-27T16:22:25Z"), ZoneOffset.UTC);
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
    }

    private final ArchiveFeedUseCase archive = mock(ArchiveFeedUseCase.class);

    private void poll(Map<URI, byte[]> feeds, GtfsTripMapping... mappings) {
        new GtfsRealtimeTripsPoller(archive, (uri, timeout) -> {
            byte[] bytes = feeds.get(uri);
            if (bytes == null) throw new IOException("connection refused: " + uri);
            return bytes;
        }, List.of(mappings), CLOCK).poll();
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
    void shouldNotWaitLongForAFeedBecauseTheNextReadingIsNear() {
        List<Duration> timeouts = new ArrayList<>();
        new GtfsRealtimeTripsPoller(archive, (uri, timeout) -> {
            timeouts.add(timeout);
            return POSITIONS;
        }, List.of(FIRST), CLOCK).poll();

        assertThat(timeouts).containsExactly(Duration.ofSeconds(10), Duration.ofSeconds(10));
    }

    @Test
    void shouldExistOnlyInTheDevAndProdProfiles() {
        assertThat(GtfsRealtimeTripsPoller.class.getAnnotation(Profile.class).value()).containsExactlyInAnyOrder("dev", "prod");
    }
}
