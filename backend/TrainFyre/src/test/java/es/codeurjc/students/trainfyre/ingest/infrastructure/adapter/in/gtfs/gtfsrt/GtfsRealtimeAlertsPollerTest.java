package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt;

import com.google.transit.realtime.GtfsRealtime.Alert;
import com.google.transit.realtime.GtfsRealtime.FeedEntity;
import es.codeurjc.students.trainfyre.common.domain.Occurrence;
import es.codeurjc.students.trainfyre.ingest.application.port.in.NoteSourceReadingUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportIncidenceUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportSourceReadUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.command.NoteSourceReadingCommand;
import es.codeurjc.students.trainfyre.ingest.domain.AffectedNetwork;
import es.codeurjc.students.trainfyre.ingest.domain.Cause;
import es.codeurjc.students.trainfyre.ingest.domain.Classification;
import es.codeurjc.students.trainfyre.ingest.domain.Description;
import es.codeurjc.students.trainfyre.ingest.domain.IncidenceReported;
import es.codeurjc.students.trainfyre.ingest.domain.Severity;
import es.codeurjc.students.trainfyre.ingest.domain.SourceKind;
import es.codeurjc.students.trainfyre.ingest.domain.SourceRead;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedKind;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedSource;
import es.codeurjc.students.trainfyre.ingest.domain.status.SourceError;
import es.codeurjc.students.trainfyre.ingest.domain.status.SourceReading;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.IncidencePoller;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.IncidencePollerContractTest;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.SourceStatusNoter;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.GtfsAlertMapping;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.GtfsRealtimeAlertsPoller;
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
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.GtfsFeedFixtures.EMPTY_FEED;
import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.GtfsFeedFixtures.alert;
import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.GtfsFeedFixtures.entity;
import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.GtfsFeedFixtures.feed;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class GtfsRealtimeAlertsPollerTest extends IncidencePollerContractTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-28T10:00:00Z"), ZoneOffset.UTC);
    private static final long START = 1796127120L;
    private static final URI FIRST_URI = URI.create("http://first.test/alerts.pb");
    private static final URI SECOND_URI = URI.create("http://second.test/alerts.pb");
    private static final byte[] TWO_ALERTS = feed(
            alert("A1", START, "First", "route-1"),
            alert("A2", START, "Second", "route-2"));

    /** A strategy that reports every alert once, on the map named like its provider and the line of its first route. */
    private record StubMapping(String provider, URI feedUri) implements GtfsAlertMapping {

        @Override
        public List<IncidenceReported> toReports(String alertId, Alert alert) {
            if (alertId.equals("BROKEN")) throw new IllegalStateException("cannot translate " + alertId);

            return List.of(new IncidenceReported(
                    provider,
                    alertId,
                    new AffectedNetwork(provider, List.of(alert.getInformedEntity(0).getRouteId())),
                    new Occurrence(ZonedDateTime.ofInstant(Instant.ofEpochSecond(START), ZoneOffset.UTC), Duration.ofHours(1)),
                    new Description(alertId, alert.getDescriptionText().getTranslation(0).getText()),
                    new Classification(Severity.LOW, Cause.OTHER)));
        }
    }

    private static final GtfsAlertMapping FIRST = new StubMapping("first", FIRST_URI);
    private static final GtfsAlertMapping SECOND = new StubMapping("second", SECOND_URI);

    @Override
    protected IncidencePoller newPoller(ReportIncidenceUseCase reportIncidenceUseCase) {
        return pollerOver(reportIncidenceUseCase, Map.of(FIRST_URI, TWO_ALERTS), FIRST);
    }

    @Override
    protected Optional<IncidencePoller> newPollerOverAnEmptySource(ReportIncidenceUseCase reportIncidenceUseCase) {
        return Optional.of(pollerOver(reportIncidenceUseCase, Map.of(FIRST_URI, EMPTY_FEED), FIRST));
    }

    @Override
    protected Class<? extends IncidencePoller> pollerType() {
        return GtfsRealtimeAlertsPoller.class;
    }

    private static IncidencePoller pollerOver(ReportIncidenceUseCase useCase, Map<URI, byte[]> feeds, GtfsAlertMapping... mappings) {
        return pollerOver(useCase, mock(ReportSourceReadUseCase.class), feeds, mappings);
    }

    private static IncidencePoller pollerOver(
            ReportIncidenceUseCase useCase, ReportSourceReadUseCase sources, Map<URI, byte[]> feeds, GtfsAlertMapping... mappings) {
        return pollerOver(useCase, sources, mock(NoteSourceReadingUseCase.class), feeds, mappings);
    }

    private static IncidencePoller pollerOver(
            ReportIncidenceUseCase useCase, ReportSourceReadUseCase sources, NoteSourceReadingUseCase status, Map<URI, byte[]> feeds,
            GtfsAlertMapping... mappings) {
        return new GtfsRealtimeAlertsPoller(useCase, sources, (uri, timeout) -> {
            byte[] bytes = feeds.get(uri);
            if (bytes == null) throw new IOException("connection refused: " + uri);
            return bytes;
        }, List.of(mappings), new SourceStatusNoter(status, CLOCK), CLOCK);
    }

    @Test
    void shouldNoteHowTheReadingOfEachProviderEnded() {
        NoteSourceReadingUseCase status = mock(NoteSourceReadingUseCase.class);
        GtfsAlertMapping third = new StubMapping("third", URI.create("http://third.test/alerts.pb"));
        byte[] page = "<html>Under maintenance</html>".getBytes(StandardCharsets.UTF_8);

        pollerOver(mock(ReportIncidenceUseCase.class), mock(ReportSourceReadUseCase.class), status,
                Map.of(FIRST_URI, EMPTY_FEED, SECOND_URI, page), FIRST, SECOND, third).poll();

        verify(status).execute(noteOf("first", new SourceReading.Good(CLOCK.instant(), null)));
        verify(status).execute(noteOf("second", new SourceReading.Failed(CLOCK.instant(), SourceError.INVALID)));
        verify(status).execute(noteOf("third", new SourceReading.Failed(CLOCK.instant(), SourceError.UNREACHABLE)));
    }

    @Test
    void shouldGoOnWithTheOtherProvidersWhenTheReadingCannotBeNoted() {
        ReportIncidenceUseCase useCase = mock(ReportIncidenceUseCase.class);
        NoteSourceReadingUseCase status = mock(NoteSourceReadingUseCase.class);
        when(status.execute(any())).thenThrow(new IllegalStateException("the database is down"));

        pollerOver(useCase, mock(ReportSourceReadUseCase.class), status, Map.of(SECOND_URI, TWO_ALERTS), FIRST, SECOND).poll();

        verify(useCase, times(2)).execute(any());
    }

    private static NoteSourceReadingCommand noteOf(String provider, SourceReading reading) {
        return new NoteSourceReadingCommand(new FeedSource(provider, FeedKind.ALERTS), reading);
    }

    private static List<IncidenceReported> reportedFrom(Map<URI, byte[]> feeds, GtfsAlertMapping... mappings) {
        ReportIncidenceUseCase useCase = mock(ReportIncidenceUseCase.class);
        pollerOver(useCase, feeds, mappings).poll();

        ArgumentCaptor<IncidenceReported> captor = ArgumentCaptor.forClass(IncidenceReported.class);
        verify(useCase, atLeast(0)).execute(captor.capture());
        return captor.getAllValues();
    }

    private static List<String> linesOf(IncidenceReported report) {
        return report.affectedNetwork().lineExternalIds();
    }

    @Test
    void shouldReadTheFeedOfEachStrategyAndReportItsAlertsWithTheStrategyIncidences() {
        List<IncidenceReported> reports = reportedFrom(Map.of(FIRST_URI, TWO_ALERTS), FIRST);

        assertThat(reports).extracting(IncidenceReported::externalId).containsExactly("A1", "A2");
        assertThat(reports).extracting(IncidenceReported::provider).containsOnly("first");
        assertThat(reports).extracting(report -> report.affectedNetwork().lineExternalIds())
                .containsExactly(List.of("route-1"), List.of("route-2"));
    }

    @Test
    void shouldReportEveryStrategyAndKeepTheOthersWhenOneFeedCannotBeRead() {
        List<IncidenceReported> reports = reportedFrom(Map.of(SECOND_URI, TWO_ALERTS), FIRST, SECOND);

        assertThat(reports).extracting(IncidenceReported::provider).containsOnly("second");
        assertThat(reports).hasSize(2);
    }

    @Test
    void shouldReadTheFeedsOfAllTheStrategies() {
        List<IncidenceReported> reports = reportedFrom(Map.of(FIRST_URI, TWO_ALERTS, SECOND_URI, TWO_ALERTS), FIRST, SECOND);

        assertThat(reports).extracting(IncidenceReported::provider).containsExactly("first", "first", "second", "second");
    }

    @Test
    void shouldIgnoreTheEntitiesThatAreNotAlerts() {
        byte[] feed = feed(
                FeedEntity.newBuilder().setId("TRIP_UPDATE").build(),
                alert("A1", START, "First", "route-1"));

        assertThat(reportedFrom(Map.of(FIRST_URI, feed), FIRST)).extracting(IncidenceReported::externalId).containsExactly("A1");
    }

    @Test
    void shouldJoinTheLinesOfTheAlertsThatShareTheIdAndTheContent() {
        byte[] feed = feed(
                alert("A1", START, "Works", "route-2"),
                alert("A2", START, "Another", "route-3"),
                alert("A1", START, "Works", "route-1"),
                alert("A1", START, "Works", "route-2"));

        List<IncidenceReported> reports = reportedFrom(Map.of(FIRST_URI, feed), FIRST);

        assertThat(reports).extracting(IncidenceReported::externalId, GtfsRealtimeAlertsPollerTest::linesOf)
                .containsExactly(tuple("A1", List.of("route-1", "route-2")), tuple("A2", List.of("route-3")));
    }

    static Stream<Arguments> ordersOfTheFeed() {
        FeedEntity detour = alert("A1", START, "Detour", "route-1");
        FeedEntity sameDetour = alert("A1", START, "Detour", "route-4");
        FeedEntity noService = alert("A1", START, "No service", "route-2");
        FeedEntity delays = alert("A1", START, "Delays", "route-3");

        return Stream.of(
                Arguments.of("in order", feed(detour, sameDetour, noService, delays)),
                Arguments.of("in another order", feed(delays, sameDetour, noService, detour)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("ordersOfTheFeed")
    void shouldKeepApartTheAlertsThatShareTheIdWithAnotherContentAndGiveThemTheSameIdsOnEveryPoll(String scenario, byte[] feed) {
        List<IncidenceReported> reports = reportedFrom(Map.of(FIRST_URI, feed), FIRST);

        assertThat(reports).extracting(IncidenceReported::externalId, report -> report.description().summary(), GtfsRealtimeAlertsPollerTest::linesOf)
                .containsExactly(
                        tuple("A1", "Detour", List.of("route-1", "route-4")),
                        tuple("A1/route-2", "No service", List.of("route-2")),
                        tuple("A1/route-3", "Delays", List.of("route-3")));
    }

    @Test
    void shouldReportOnlyTheFirstOfTwoAlertsThatShareTheIdAndTheLineSoTheyDoNotOverwriteEachOtherOnEveryPoll() {
        byte[] feed = feed(
                alert("A1", START, "First", "route-1"),
                alert("A1", START, "Repeated", "route-1"));

        List<IncidenceReported> reports = reportedFrom(Map.of(FIRST_URI, feed), FIRST);

        assertThat(reports).singleElement().satisfies(report -> assertThat(report.description().summary()).isEqualTo("First"));
    }

    @Test
    void shouldKeepReportingTheOtherAlertsWhenTheStrategyCannotTranslateOne() {
        byte[] feed = feed(
                alert("A1", START, "First", "route-1"),
                entity("BROKEN", GtfsFeedFixtures.alertWith("Broken", START)),
                alert("A2", START, "Second", "route-2"));

        assertThat(reportedFrom(Map.of(FIRST_URI, feed), FIRST)).extracting(IncidenceReported::externalId).containsExactly("A1", "A2");
    }

    @ParameterizedTest(name = "[{index}] {0} bytes")
    @ValueSource(ints = {0, 1, 5})
    void shouldNotFailNorReportWhenTheFeedIsNotValid(int length) {
        ReportIncidenceUseCase useCase = mock(ReportIncidenceUseCase.class);
        byte[] garbage = new byte[length];
        Arrays.fill(garbage, (byte) 0xff);

        assertThatCode(pollerOver(useCase, Map.of(FIRST_URI, garbage), FIRST)::poll).doesNotThrowAnyException();

        verifyNoInteractions(useCase);
    }

    @Test
    void shouldNotFailNorReportWhenTheFeedCannotBeRead() {
        ReportIncidenceUseCase useCase = mock(ReportIncidenceUseCase.class);

        assertThatCode(pollerOver(useCase, Map.of(), FIRST)::poll).doesNotThrowAnyException();

        verifyNoInteractions(useCase);
    }

    @Test
    void shouldNoteThatTheIncidencesWereReadAlsoWhenThereAreNone() {
        ReportSourceReadUseCase sources = mock(ReportSourceReadUseCase.class);

        pollerOver(mock(ReportIncidenceUseCase.class), sources, Map.of(FIRST_URI, EMPTY_FEED), FIRST, SECOND).poll();

        verify(sources).execute(new SourceRead("first", SourceKind.INCIDENCES, CLOCK.instant()));
        verifyNoMoreInteractions(sources);
    }

    @Test
    void shouldGoOnWithTheOtherProvidersWhenAReadingCannotBeNoted() {
        ReportIncidenceUseCase useCase = mock(ReportIncidenceUseCase.class);
        ReportSourceReadUseCase sources = mock(ReportSourceReadUseCase.class);
        when(sources.execute(any())).thenThrow(new IllegalStateException("the database is down"));

        pollerOver(useCase, sources, Map.of(FIRST_URI, EMPTY_FEED, SECOND_URI, TWO_ALERTS), FIRST, SECOND).poll();

        verify(useCase, times(2)).execute(any());
    }

    @Test
    void shouldExistOnlyInTheDevAndProdProfiles() {
        Profile profile = GtfsRealtimeAlertsPoller.class.getAnnotation(Profile.class);

        assertThat(profile).isNotNull();
        assertThat(profile.value()).containsExactlyInAnyOrder("dev", "prod");
    }
}
