package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic;

import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportNetworkMapUseCase;
import es.codeurjc.students.trainfyre.ingest.domain.MapDescription;
import es.codeurjc.students.trainfyre.ingest.domain.NetworkMapReported;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.NetworkMapPoller;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.NetworkMapPollerContractTest;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsRoute;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticFeed;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticMapMapping;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticMapsPoller;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.annotation.Profile;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticFixtures.routesZip;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class GtfsStaticMapsPollerTest extends NetworkMapPollerContractTest {

    private static final URI FIRST_URI = URI.create("http://first.test/gtfs.zip");
    private static final URI SECOND_URI = URI.create("http://second.test/gtfs.zip");
    private static final ZoneId ZONE = ZoneId.of("Europe/Madrid");
    private static final String ROUTES = "route_id,route_short_name,route_long_name,route_type\n"
            + "R1,1,First line,3\nR2,2,Second line,3\n";

    /** A strategy that builds its maps from the feed with the given function. */
    private record StubMapping(String provider, URI feedUri, Function<GtfsStaticFeed, List<NetworkMapReported>> maps)
            implements GtfsStaticMapMapping {

        @Override
        public List<NetworkMapReported> toReports(GtfsStaticFeed feed) {
            return maps.apply(feed);
        }
    }

    /** One map named like the provider, with a line for each route. */
    private static GtfsStaticMapMapping mappingOf(String provider, URI feedUri) {
        return new StubMapping(provider, feedUri, feed -> List.of(mapOf(provider, "map", provider, feed)));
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
        GtfsStaticMapMapping empty = new StubMapping("empty", FIRST_URI, feed -> List.of());

        return Optional.of(pollerOver(reportNetworkMapUseCase, Map.of(FIRST_URI, TWO_ROUTES), empty));
    }

    @Override
    protected Class<? extends NetworkMapPoller> pollerType() {
        return GtfsStaticMapsPoller.class;
    }

    private static NetworkMapPoller pollerOver(ReportNetworkMapUseCase useCase, Map<URI, byte[]> feeds, GtfsStaticMapMapping... mappings) {
        return new GtfsStaticMapsPoller(useCase, uri -> {
            byte[] bytes = feeds.get(uri);
            if (bytes == null) throw new IOException("connection refused: " + uri);
            return bytes;
        }, List.of(mappings));
    }

    private static List<NetworkMapReported> reportedFrom(Map<URI, byte[]> feeds, GtfsStaticMapMapping... mappings) {
        ReportNetworkMapUseCase useCase = mock(ReportNetworkMapUseCase.class);
        pollerOver(useCase, feeds, mappings).poll();

        ArgumentCaptor<NetworkMapReported> captor = ArgumentCaptor.forClass(NetworkMapReported.class);
        verify(useCase, atLeast(0)).execute(captor.capture());
        return captor.getAllValues();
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
        GtfsStaticMapMapping broken = new StubMapping("broken", FIRST_URI, feed -> {
            throw new IllegalStateException("cannot translate");
        });

        List<NetworkMapReported> reports = reportedFrom(Map.of(FIRST_URI, TWO_ROUTES, SECOND_URI, TWO_ROUTES), broken, SECOND);

        assertThat(reports).extracting(NetworkMapReported::provider).containsExactly("second");
    }

    @Test
    void shouldReportOnlyTheFirstOfTwoMapsThatShareTheIdentitySoTheyDoNotOverwriteEachOtherOnEveryPoll() {
        GtfsStaticMapMapping twice = new StubMapping("first", FIRST_URI, feed ->
                List.of(mapOf("first", "map", "First", feed), mapOf("first", "map", "Repeated", feed)));

        List<NetworkMapReported> reports = reportedFrom(Map.of(FIRST_URI, TWO_ROUTES), twice);

        assertThat(reports).singleElement().satisfies(report -> assertThat(report.description().name()).isEqualTo("First"));
    }

    @Test
    void shouldNotFailNorReportWhenNothingCanBeRead() {
        ReportNetworkMapUseCase useCase = mock(ReportNetworkMapUseCase.class);

        assertThatCode(pollerOver(useCase, Map.of(), FIRST)::poll).doesNotThrowAnyException();

        verifyNoInteractions(useCase);
    }

    @Test
    void shouldExistOnlyInTheDevProfile() {
        Profile profile = GtfsStaticMapsPoller.class.getAnnotation(Profile.class);

        assertThat(profile).isNotNull();
        assertThat(profile.value()).containsExactly("dev");
    }
}
