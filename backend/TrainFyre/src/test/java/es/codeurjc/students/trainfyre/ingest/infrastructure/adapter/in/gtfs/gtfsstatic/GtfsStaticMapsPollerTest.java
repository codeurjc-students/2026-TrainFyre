package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic;

import es.codeurjc.students.trainfyre.ingest.application.port.in.ArchiveFeedUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportNetworkMapUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.command.ArchiveFeedCommand;
import es.codeurjc.students.trainfyre.ingest.domain.GeoPoint;
import es.codeurjc.students.trainfyre.ingest.domain.LineGeometry;
import es.codeurjc.students.trainfyre.ingest.domain.LineName;
import es.codeurjc.students.trainfyre.ingest.domain.LinePath;
import es.codeurjc.students.trainfyre.ingest.domain.MapDescription;
import es.codeurjc.students.trainfyre.ingest.domain.NetworkMapReported;
import es.codeurjc.students.trainfyre.ingest.domain.ReportedLine;
import es.codeurjc.students.trainfyre.ingest.domain.TransportMode;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedKind;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedReading;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedSource;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.NetworkMapPoller;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.NetworkMapPollerContractTest;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsRoute;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticFeed;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticMapMapping;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticMapsPoller;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.context.annotation.Profile;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticFixtures.routesZip;
import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticFixtures.zip;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class GtfsStaticMapsPollerTest extends NetworkMapPollerContractTest {

    private static final URI FIRST_URI = URI.create("http://first.test/gtfs.zip");
    private static final URI SECOND_URI = URI.create("http://second.test/gtfs.zip");
    private static final ZoneId ZONE = ZoneId.of("Europe/Madrid");
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-27T07:20:00Z"), ZoneOffset.UTC);
    private static final String ROUTES = "route_id,route_short_name,route_long_name,route_type\n"
            + "R1,1,First line,3\nR2,2,Second line,3\n";

    /** A strategy that builds its maps from the feed with the given function. */
    private record StubMapping(String provider, URI feedUri, boolean readsGeometry, Function<GtfsStaticFeed, List<NetworkMapReported>> maps)
            implements GtfsStaticMapMapping {

        @Override
        public List<NetworkMapReported> toReports(GtfsStaticFeed feed) {
            return maps.apply(feed);
        }
    }

    /** One map named like the provider, with a line for each route. */
    private static GtfsStaticMapMapping mappingOf(String provider, URI feedUri) {
        return new StubMapping(provider, feedUri, false, feed -> List.of(mapOf(provider, "map", provider, feed)));
    }

    private static NetworkMapReported mapOf(String provider, String externalId, String name, GtfsStaticFeed feed) {
        return new NetworkMapReported(provider, externalId, new MapDescription(name, ZONE, null, null),
                feed.routes().stream().map(GtfsRoute::toLine).toList());
    }

    private static final GtfsStaticMapMapping FIRST = mappingOf("first", FIRST_URI);
    private static final GtfsStaticMapMapping SECOND = mappingOf("second", SECOND_URI);
    private static final byte[] TWO_ROUTES = routesZip(ROUTES);

    @Override
    protected NetworkMapPoller newPoller(ReportNetworkMapUseCase reportNetworkMapUseCase) {
        return pollerOver(reportNetworkMapUseCase, Map.of(FIRST_URI, TWO_ROUTES, SECOND_URI, TWO_ROUTES), FIRST, SECOND);
    }

    @Override
    protected Optional<NetworkMapPoller> newPollerOverAnEmptySource(ReportNetworkMapUseCase reportNetworkMapUseCase) {
        GtfsStaticMapMapping empty = new StubMapping("empty", FIRST_URI, false, feed -> List.of());

        return Optional.of(pollerOver(reportNetworkMapUseCase, Map.of(FIRST_URI, TWO_ROUTES), empty));
    }

    @Override
    protected Class<? extends NetworkMapPoller> pollerType() {
        return GtfsStaticMapsPoller.class;
    }

    private static NetworkMapPoller pollerOver(ReportNetworkMapUseCase useCase, Map<URI, byte[]> feeds, GtfsStaticMapMapping... mappings) {
        return pollerOver(useCase, reading -> null, feeds, mappings);
    }

    private static NetworkMapPoller pollerOver(
            ReportNetworkMapUseCase useCase, ArchiveFeedUseCase archive, Map<URI, byte[]> feeds, GtfsStaticMapMapping... mappings) {
        return new GtfsStaticMapsPoller(useCase, archive, (uri, timeout) -> {
            byte[] bytes = feeds.get(uri);
            if (bytes == null) throw new IOException("connection refused: " + uri);
            return bytes;
        }, List.of(mappings), CLOCK);
    }

    private static List<NetworkMapReported> reportedFrom(Map<URI, byte[]> feeds, GtfsStaticMapMapping... mappings) {
        ReportNetworkMapUseCase useCase = mock(ReportNetworkMapUseCase.class);
        pollerOver(useCase, feeds, mappings).poll();

        ArgumentCaptor<NetworkMapReported> captor = ArgumentCaptor.forClass(NetworkMapReported.class);
        verify(useCase, atLeast(0)).execute(captor.capture());
        return captor.getAllValues();
    }

    @Test
    void shouldWaitAMinuteForAMapBecauseItIsBigAndNotReadAgainForHours() {
        List<Duration> timeouts = new ArrayList<>();
        new GtfsStaticMapsPoller(mock(ReportNetworkMapUseCase.class), reading -> null, (uri, timeout) -> {
            timeouts.add(timeout);
            return TWO_ROUTES;
        }, List.of(FIRST), CLOCK).poll();

        assertThat(timeouts).containsExactly(Duration.ofMinutes(1));
    }

    @Test
    void shouldReadTheZipOfEachStrategyAndReportTheMapsItBuildsFromTheRoutes() {
        List<NetworkMapReported> reports = reportedFrom(Map.of(FIRST_URI, TWO_ROUTES), FIRST);

        assertThat(reports).singleElement().satisfies(report -> {
            assertThat(report.provider()).isEqualTo("first");
            assertThat(report.lines()).extracting(line -> line.externalId()).containsExactly("R1", "R2");
        });
    }

    @Test
    void shouldReadTheZipsOfAllTheStrategiesInOrder() {
        List<NetworkMapReported> reports = reportedFrom(Map.of(FIRST_URI, TWO_ROUTES, SECOND_URI, TWO_ROUTES), FIRST, SECOND);

        assertThat(reports).extracting(NetworkMapReported::provider).containsExactly("first", "second");
    }

    @Test
    void shouldKeepTheOtherStrategiesWhenOneZipCannotBeRead() {
        List<NetworkMapReported> reports = reportedFrom(Map.of(SECOND_URI, TWO_ROUTES), FIRST, SECOND);

        assertThat(reports).extracting(NetworkMapReported::provider).containsExactly("second");
    }

    @Test
    void shouldKeepTheOtherStrategiesWhenOneZipIsNotValid() {
        byte[] notAZip = "not a zip".getBytes(StandardCharsets.UTF_8);

        List<NetworkMapReported> reports = reportedFrom(Map.of(FIRST_URI, notAZip, SECOND_URI, TWO_ROUTES), FIRST, SECOND);

        assertThat(reports).extracting(NetworkMapReported::provider).containsExactly("second");
    }

    @Test
    void shouldKeepTheOtherStrategiesWhenOneCannotBuildItsMaps() {
        GtfsStaticMapMapping broken = new StubMapping("broken", FIRST_URI, false, feed -> {
            throw new IllegalStateException("cannot translate");
        });

        List<NetworkMapReported> reports = reportedFrom(Map.of(FIRST_URI, TWO_ROUTES, SECOND_URI, TWO_ROUTES), broken, SECOND);

        assertThat(reports).extracting(NetworkMapReported::provider).containsExactly("second");
    }

    @Test
    void shouldReportOnlyTheFirstOfTwoMapsThatShareTheIdentitySoTheyDoNotOverwriteEachOtherOnEveryPoll() {
        GtfsStaticMapMapping twice = new StubMapping("first", FIRST_URI, false, feed ->
                List.of(mapOf("first", "map", "First", feed), mapOf("first", "map", "Repeated", feed)));

        List<NetworkMapReported> reports = reportedFrom(Map.of(FIRST_URI, TWO_ROUTES), twice);

        assertThat(reports).singleElement().satisfies(report -> assertThat(report.description().name()).isEqualTo("First"));
    }

    @Test
    void shouldKeepTheZipOfEachProviderAsItsTimetable() {
        ArchiveFeedUseCase archive = mock(ArchiveFeedUseCase.class);
        byte[] another = routesZip(ROUTES + "R3,3,Third line,3\n");

        pollerOver(mock(ReportNetworkMapUseCase.class), archive, Map.of(FIRST_URI, TWO_ROUTES, SECOND_URI, another), FIRST, SECOND).poll();

        ArgumentCaptor<ArchiveFeedCommand> captor = ArgumentCaptor.forClass(ArchiveFeedCommand.class);
        verify(archive, times(2)).execute(captor.capture());
        assertThat(captor.getAllValues()).extracting(ArchiveFeedCommand::getReading).containsExactly(
                new FeedReading(new FeedSource("first", FeedKind.TIMETABLE), CLOCK.instant()),
                new FeedReading(new FeedSource("second", FeedKind.TIMETABLE), CLOCK.instant()));
        assertThat(captor.getAllValues()).extracting(ArchiveFeedCommand::getContent).containsExactly(TWO_ROUTES, another);
    }

    static Stream<Arguments> feedsThatCannotReplaceATimetable() {
        return Stream.of(
                Arguments.of("a page instead of a zip", "<html>".getBytes(StandardCharsets.UTF_8)),
                Arguments.of("a zip without lines", routesZip("route_id,route_short_name\n")));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("feedsThatCannotReplaceATimetable")
    void shouldNotKeepWhatHasNoMaps(String scenario, byte[] feed) {
        ArchiveFeedUseCase archive = mock(ArchiveFeedUseCase.class);
        GtfsStaticMapMapping onlyWithLines = new StubMapping("first", FIRST_URI, false, content ->
                content.routes().isEmpty() ? List.of() : List.of(mapOf("first", "map", "First", content)));

        pollerOver(mock(ReportNetworkMapUseCase.class), archive, Map.of(FIRST_URI, feed), onlyWithLines).poll();

        verifyNoInteractions(archive);
    }

    @Test
    void shouldReportTheMapsAlthoughTheZipCannotBeKept() {
        ArchiveFeedUseCase archive = mock(ArchiveFeedUseCase.class);
        when(archive.execute(any())).thenThrow(new IllegalStateException("the storage is down"));
        ReportNetworkMapUseCase useCase = mock(ReportNetworkMapUseCase.class);

        pollerOver(useCase, archive, Map.of(FIRST_URI, TWO_ROUTES), FIRST).poll();

        verify(useCase).execute(any());
    }

    @Test
    void shouldNotFailNorReportWhenNothingCanBeRead() {
        ReportNetworkMapUseCase useCase = mock(ReportNetworkMapUseCase.class);

        assertThatCode(pollerOver(useCase, Map.of(), FIRST)::poll).doesNotThrowAnyException();

        verifyNoInteractions(useCase);
    }

    @Test
    void shouldExistOnlyInTheDevAndProdProfiles() {
        Profile profile = GtfsStaticMapsPoller.class.getAnnotation(Profile.class);

        assertThat(profile).isNotNull();
        assertThat(profile.value()).containsExactlyInAnyOrder("dev", "prod");
    }

    @ParameterizedTest(name = "readsGeometry={0}")
    @ValueSource(booleans = {true, false})
    void shouldReadTheGeometryOfTheFeedOnlyWhenTheStrategyAsksForIt(boolean readsGeometry) {
        byte[] zip = zip(Map.of(
                "routes.txt", ROUTES,
                "trips.txt", "route_id,service_id,trip_id,shape_id\nR1,S,T1,SH1\n",
                "shapes.txt", "shape_id,shape_pt_lat,shape_pt_lon,shape_pt_sequence\nSH1,40.0,-3.0,1\nSH1,40.1,-3.1,2\n"));
        GtfsStaticMapMapping mapping = new StubMapping("first", FIRST_URI, readsGeometry, feed -> List.of(new NetworkMapReported(
                "first", "map", new MapDescription("First", ZONE, null, null),
                List.of(new ReportedLine("R1", new LineName("1", "One"), TransportMode.BUS, null, feed.geometryOf("R1"))))));

        List<NetworkMapReported> reports = reportedFrom(Map.of(FIRST_URI, zip), mapping);

        LineGeometry expected = readsGeometry
                ? new LineGeometry(List.of(new LinePath(List.of(new GeoPoint(40.0, -3.0), new GeoPoint(40.1, -3.1)))))
                : null;
        assertThat(reports.getFirst().lines().getFirst().geometry()).isEqualTo(expected);
    }
}
