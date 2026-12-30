package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.renfe;

import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportIncidenceUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportSourceReadUseCase;
import es.codeurjc.students.trainfyre.ingest.domain.IncidenceReported;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.IncidencePoller;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.IncidencePollerContractTest;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.SourceStatusNoter;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.GtfsRealtimeAlertsPoller;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.renfe.RenfeAlertMapping;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.GtfsFeedFixtures.EMPTY_FEED;
import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.GtfsFeedFixtures.alert;
import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.GtfsFeedFixtures.feed;
import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.GtfsFeedFixtures.stopAlert;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/** The generic poller with the Renfe strategy, over feeds like the one Renfe publishes. */
class RenfeGtfsRealtimePollerTest extends IncidencePollerContractTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-04T11:25:00Z"), ZoneOffset.UTC);
    private static final long START = 1796127120L;
    private static final byte[] MADRID_FEED = feed(
            alert("AVISO_1", START, "Por obras, los trenes no prestarán servicio entre Atocha y Chamartín.", "10T0011C4", "10T0012C4"),
            alert("AVISO_2", START, "Retrasos por avería de un tren.", "10T0007C3"),
            alert("AVISO_3", START, "Servicio suspendido por huelga en Barcelona.", "51T0139R13"));

    @Override
    protected IncidencePoller newPoller(ReportIncidenceUseCase reportIncidenceUseCase) {
        return pollerOver(reportIncidenceUseCase, MADRID_FEED);
    }

    @Override
    protected Optional<IncidencePoller> newPollerOverAnEmptySource(ReportIncidenceUseCase reportIncidenceUseCase) {
        return Optional.of(pollerOver(reportIncidenceUseCase, EMPTY_FEED));
    }

    @Override
    protected Class<? extends IncidencePoller> pollerType() {
        return GtfsRealtimeAlertsPoller.class;
    }

    private static IncidencePoller pollerOver(ReportIncidenceUseCase useCase, byte[] feed) {
        RenfeAlertMapping mapping = new RenfeAlertMapping(CLOCK, RenfeAlertMapping.DEFAULT_FEED_URL);

        return new GtfsRealtimeAlertsPoller(useCase, mock(ReportSourceReadUseCase.class), (uri, timeout) -> feed, List.of(mapping), mock(SourceStatusNoter.class), CLOCK);
    }

    private static List<IncidenceReported> reportedFrom(byte[] feed) {
        ReportIncidenceUseCase useCase = mock(ReportIncidenceUseCase.class);
        pollerOver(useCase, feed).poll();

        ArgumentCaptor<IncidenceReported> captor = ArgumentCaptor.forClass(IncidenceReported.class);
        verify(useCase, atLeast(0)).execute(captor.capture());
        return captor.getAllValues();
    }

    @Test
    void shouldReportTheAlertsOfEveryNucleusEvenWhenTheirMapIsNotKnown() {
        List<IncidenceReported> reports = reportedFrom(MADRID_FEED);

        assertThat(reports).extracting(IncidenceReported::externalId).containsExactly("AVISO_1", "AVISO_2", "AVISO_3");
        assertThat(reports).extracting(report -> report.affectedNetwork().mapExternalId()).containsExactly("10", "10", "51");
    }

    @Test
    void shouldSkipTheAlertsWithoutRoutesAndReportTheOthers() {
        byte[] feed = feed(
                stopAlert("INFO_1", START, "Ascensor averiado.", "10200"),
                alert("AVISO_1", START, "Retrasos por avería.", "10T0007C3"));

        assertThat(reportedFrom(feed)).extracting(IncidenceReported::externalId).containsExactly("AVISO_1");
    }
}
