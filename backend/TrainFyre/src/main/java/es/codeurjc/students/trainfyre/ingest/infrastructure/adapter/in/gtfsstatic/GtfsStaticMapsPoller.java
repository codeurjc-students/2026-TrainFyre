package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfsstatic;

import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportNetworkMapUseCase;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.NetworkMapPoller;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfsrt.GtfsFeedReader;

import java.util.List;

public class GtfsStaticMapsPoller implements NetworkMapPoller {

    private final ReportNetworkMapUseCase reportNetworkMapUseCase;
    private final GtfsFeedReader feedReader;
    private final List<GtfsStaticMapMapping> mappings;

    public GtfsStaticMapsPoller(
            ReportNetworkMapUseCase reportNetworkMapUseCase, GtfsFeedReader feedReader, List<GtfsStaticMapMapping> mappings) {
        this.reportNetworkMapUseCase = reportNetworkMapUseCase;
        this.feedReader = feedReader;
        this.mappings = List.copyOf(mappings);
    }

    @Override
    public void poll() {
    }
}
