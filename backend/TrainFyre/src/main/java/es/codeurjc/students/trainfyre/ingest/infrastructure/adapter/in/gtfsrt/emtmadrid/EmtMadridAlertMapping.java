package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfsrt.emtmadrid;

import com.google.transit.realtime.GtfsRealtime.Alert;
import es.codeurjc.students.trainfyre.ingest.domain.IncidenceReported;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfsrt.GtfsAlertMapping;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.time.Clock;
import java.util.List;

/**
 * The EMT Madrid strategy for GTFS-Realtime alerts.
 */
@Component
@Profile("dev")
public class EmtMadridAlertMapping implements GtfsAlertMapping {

    public static final String PROVIDER = "emt-madrid";
    public static final String MAP_EXTERNAL_ID = "madrid";
    public static final String DEFAULT_FEED_URL = "https://openapi.emtmadrid.es/v1/bus/servicealerts/proto";

    public EmtMadridAlertMapping(Clock clock, @Value("${trainfyre.ingest.emt-madrid.alerts-url:" + DEFAULT_FEED_URL + "}") String feedUrl) {
        throw new UnsupportedOperationException();
    }

    @Override
    public String provider() {
        throw new UnsupportedOperationException();
    }

    @Override
    public URI feedUri() {
        throw new UnsupportedOperationException();
    }

    @Override
    public List<IncidenceReported> toReports(String alertId, Alert alert) {
        throw new UnsupportedOperationException();
    }
}
