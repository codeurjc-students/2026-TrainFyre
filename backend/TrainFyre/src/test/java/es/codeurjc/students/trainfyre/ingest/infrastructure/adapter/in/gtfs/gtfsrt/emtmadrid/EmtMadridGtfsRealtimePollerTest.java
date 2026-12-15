package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.emtmadrid;

import com.google.transit.realtime.GtfsRealtime.Alert;
import com.google.transit.realtime.GtfsRealtime.EntitySelector;
import com.google.transit.realtime.GtfsRealtime.FeedEntity;
import com.google.transit.realtime.GtfsRealtime.TimeRange;
import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportIncidenceUseCase;
import es.codeurjc.students.trainfyre.ingest.domain.IncidenceReported;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.IncidencePoller;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.IncidencePollerContractTest;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.GtfsRealtimeAlertsPoller;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.emtmadrid.EmtMadridAlertMapping;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.GtfsFeedFixtures.EMPTY_FEED;
import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.GtfsFeedFixtures.entity;
import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.GtfsFeedFixtures.feed;
import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.GtfsFeedFixtures.translated;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/** The generic poller with the EMT Madrid strategy, over feeds like the one EMT publishes: one entity for each line. */
class EmtMadridGtfsRealtimePollerTest extends IncidencePollerContractTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-04T11:25:00Z"), ZoneOffset.UTC);
    private static final byte[] EMT_FEED = feed(
            alert("UUID-1-6", "Obras en Jacinto Benavente.", "006"),
            alert("UUID-1-26", "Obras en Jacinto Benavente.", "026"),
            alert("UUID-2-N22", "Supresión de parada.", "N22"));

    @Override
    protected IncidencePoller newPoller(ReportIncidenceUseCase reportIncidenceUseCase) {
        return pollerOver(reportIncidenceUseCase, EMT_FEED);
    }

    @Override
    protected Optional<IncidencePoller> newPollerOverAnEmptySource(ReportIncidenceUseCase reportIncidenceUseCase) {
        return Optional.of(pollerOver(reportIncidenceUseCase, EMPTY_FEED));
    }

    @Override
    protected Class<? extends IncidencePoller> pollerType() {
        return GtfsRealtimeAlertsPoller.class;
    }

    private static FeedEntity alert(String id, String text, String routeId) {
        return entity(id, Alert.newBuilder()
                .setHeaderText(translated(text))
                .setCause(Alert.Cause.CONSTRUCTION)
                .setEffect(Alert.Effect.DETOUR)
                .addActivePeriod(TimeRange.newBuilder().setStart(1796284800L).setEnd(1796889600L))
                .addInformedEntity(EntitySelector.newBuilder().setRouteId(routeId)));
    }

    private static IncidencePoller pollerOver(ReportIncidenceUseCase useCase, byte[] feed) {
        EmtMadridAlertMapping mapping = new EmtMadridAlertMapping(CLOCK, EmtMadridAlertMapping.DEFAULT_FEED_URL);

        return new GtfsRealtimeAlertsPoller(useCase, uri -> feed, List.of(mapping));
    }

    @Test
    void shouldReportEveryAlertOfTheFeedOnTheMadridMapWithItsLine() {
        ReportIncidenceUseCase useCase = mock(ReportIncidenceUseCase.class);
        pollerOver(useCase, EMT_FEED).poll();

        ArgumentCaptor<IncidenceReported> captor = ArgumentCaptor.forClass(IncidenceReported.class);
        verify(useCase, atLeast(0)).execute(captor.capture());

        assertThat(captor.getAllValues()).extracting(IncidenceReported::externalId)
                .containsExactly("UUID-1-6", "UUID-1-26", "UUID-2-N22");
        assertThat(captor.getAllValues()).extracting(report -> report.affectedNetwork().lineExternalIds())
                .containsExactly(List.of("006"), List.of("026"), List.of("N22"));
        assertThat(captor.getAllValues()).extracting(report -> report.affectedNetwork().mapExternalId())
                .containsOnly("madrid");
    }
}
