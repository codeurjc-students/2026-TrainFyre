package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.renfe;

import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportNetworkMapUseCase;
import es.codeurjc.students.trainfyre.ingest.domain.NetworkMapReported;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.NetworkMapPoller;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.NetworkMapPollerContractTest;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.SourceStatusNoter;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticMapsPoller;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsTimetableArchive;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Optional;

import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticFixtures.routesZip;
import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticFixtures.withoutTimetables;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/** The generic poller with the Renfe strategy, over a zip like the one Renfe publishes: padded values, every nucleus and two routes for each line. */
class RenfeGtfsStaticPollerTest extends NetworkMapPollerContractTest {

    private static final String ROUTES = "route_id,route_short_name,route_long_name,route_type,route_color,route_text_color\n"
            + "10T0001C1  ,C1  ,Principe Pio                            -Aeropuerto-T4                           ,2,75B6E0,FFFFFF\n"
            + "10T0002C1  ,C1  ,Aeropuerto-T4                           -Principe Pio                            ,2,75B6E0,FFFFFF\n"
            + "10T0013C4a ,C4a ,Alcobendas-S.Sebast. de los Reyes       -Parla                                   ,2,2C2A86,FFFFFF\n"
            + "51T0001R1  ,R1  ,Molins de Rei-L'Hospitalet             ,2,70B3E0,FFFFFF\n";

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
        RenfeMapMapping mapping = new RenfeMapMapping(RenfeMapMapping.DEFAULT_FEED_URL);

        return new GtfsStaticMapsPoller(
                useCase, withoutTimetables(), mock(GtfsTimetableArchive.class), mock(SourceStatusNoter.class), (uri, timeout) -> routesZip(routes), List.of(mapping));
    }

    @Test
    void shouldReportTheMapOfEachNucleusOfTheZipWithOneLineForEachLineCode() {
        ReportNetworkMapUseCase useCase = mock(ReportNetworkMapUseCase.class);
        pollerOver(useCase, ROUTES).poll();

        ArgumentCaptor<NetworkMapReported> captor = ArgumentCaptor.forClass(NetworkMapReported.class);
        verify(useCase, times(2)).execute(captor.capture());
        NetworkMapReported madrid = captor.getAllValues().getFirst();

        assertThat(captor.getAllValues()).extracting(NetworkMapReported::externalId).containsExactly("10", "51");
        assertThat(madrid.provider()).isEqualTo("renfe");
        assertThat(madrid.lines()).extracting(line -> line.externalId()).containsExactly("C1", "C4");
        assertThat(madrid.lines().getFirst().name().longName()).isEqualTo("Principe Pio - Aeropuerto-T4");
    }
}
