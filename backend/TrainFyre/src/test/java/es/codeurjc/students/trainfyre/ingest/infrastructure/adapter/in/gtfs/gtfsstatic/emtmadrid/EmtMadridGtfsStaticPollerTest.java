package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.emtmadrid;

import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportNetworkMapUseCase;
import es.codeurjc.students.trainfyre.ingest.domain.NetworkMapReported;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.NetworkMapPoller;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.NetworkMapPollerContractTest;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.SourceStatusNoter;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticMapsPoller;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsTimetableArchive;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.emtmadrid.EmtMadridMapMapping;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Optional;

import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticFixtures.routesZip;
import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticFixtures.withoutTimetables;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/** The generic poller with the EMT Madrid strategy, over a zip like the one EMT publishes: one map with a line for each route. */
class EmtMadridGtfsStaticPollerTest extends NetworkMapPollerContractTest {

    private static final String ROUTES = "route_id,agency_id,route_short_name,route_long_name,route_desc,route_type,route_url,route_color,route_text_color\n"
            + "001,EMT,1,Plaza de Cristo Rey - Prosperidad,,3,,0178BC,FFFFFF\n"
            + "027,EMT,27,Glorieta de Embajadores - Plaza de Castilla,,3,,0178BC,FFFFFF\n";

    @Override
    protected NetworkMapPoller newPoller(ReportNetworkMapUseCase reportNetworkMapUseCase) {
        return pollerOver(reportNetworkMapUseCase, ROUTES);
    }

    @Override
    protected Optional<NetworkMapPoller> newPollerOverAnEmptySource(ReportNetworkMapUseCase reportNetworkMapUseCase) {
        return Optional.of(pollerOver(reportNetworkMapUseCase, "route_id,route_short_name\n"));
    }

    @Override
    protected Class<? extends NetworkMapPoller> pollerType() {
        return GtfsStaticMapsPoller.class;
    }

    private static NetworkMapPoller pollerOver(ReportNetworkMapUseCase useCase, String routes) {
        EmtMadridMapMapping mapping = new EmtMadridMapMapping(EmtMadridMapMapping.DEFAULT_FEED_URL);

        return new GtfsStaticMapsPoller(
                useCase, withoutTimetables(), mock(GtfsTimetableArchive.class), mock(SourceStatusNoter.class), (uri, timeout) -> routesZip(routes), List.of(mapping));
    }

    @Test
    void shouldReportTheMadridMapWithTheLinesOfTheZip() {
        ReportNetworkMapUseCase useCase = mock(ReportNetworkMapUseCase.class);
        pollerOver(useCase, ROUTES).poll();

        ArgumentCaptor<NetworkMapReported> captor = ArgumentCaptor.forClass(NetworkMapReported.class);
        verify(useCase).execute(captor.capture());

        assertThat(captor.getValue().provider()).isEqualTo("emt-madrid");
        assertThat(captor.getValue().externalId()).isEqualTo("madrid");
        assertThat(captor.getValue().lines()).extracting(line -> line.externalId()).containsExactly("001", "027");
    }
}
