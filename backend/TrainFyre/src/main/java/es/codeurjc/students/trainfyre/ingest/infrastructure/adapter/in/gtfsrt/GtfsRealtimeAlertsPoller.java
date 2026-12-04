package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfsrt;

import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportIncidenceUseCase;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.IncidencePoller;

import java.util.List;

public class GtfsRealtimeAlertsPoller implements IncidencePoller {

    public GtfsRealtimeAlertsPoller(
            ReportIncidenceUseCase reportIncidenceUseCase, GtfsFeedReader feedReader, List<GtfsAlertMapping> mappings) {
    }

    @Override
    public void poll() {
        throw new UnsupportedOperationException();
    }
}
