package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.metromadrid;

import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportNetworkMapUseCase;
import es.codeurjc.students.trainfyre.ingest.domain.NetworkMapReported;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.NetworkMapPoller;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.NetworkMapPollerContractTest;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticMapsPoller;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Optional;

import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticFixtures.routesZip;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/** The generic poller with the Metro de Madrid strategy, over a zip like the one the consortium publishes (with a byte order mark). */
class MetroMadridGtfsStaticPollerTest extends NetworkMapPollerContractTest {

    private static final String ROUTES = "﻿route_id,agency_id,route_short_name,route_long_name,route_desc,route_type,route_url,route_color,route_text_color\n"
            + "4__1___,CRTM,1,Pinar de Chamartín-Valdecarros,,1,https://www.crtm.es/4__1___.aspx,2DBEF0,FFFFFF\n"
            + "4__2___,CRTM,2,Las Rosas-Cuatro Caminos,,1,https://www.crtm.es/4__2___.aspx,ED1C24,FFFFFF\n";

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
        MetroMadridMapMapping mapping = new MetroMadridMapMapping(MetroMadridMapMapping.DEFAULT_FEED_URL);

        return new GtfsStaticMapsPoller(useCase, uri -> routesZip(routes), List.of(mapping));
    }

    @Test
    void shouldReportTheMetroMapWithTheLinesOfTheZip() {
        ReportNetworkMapUseCase useCase = mock(ReportNetworkMapUseCase.class);
        pollerOver(useCase, ROUTES).poll();

        ArgumentCaptor<NetworkMapReported> captor = ArgumentCaptor.forClass(NetworkMapReported.class);
        verify(useCase).execute(captor.capture());

        assertThat(captor.getValue().provider()).isEqualTo("metro-madrid");
        assertThat(captor.getValue().externalId()).isEqualTo("madrid");
        assertThat(captor.getValue().lines()).extracting(line -> line.externalId()).containsExactly("4__1___", "4__2___");
    }
}
