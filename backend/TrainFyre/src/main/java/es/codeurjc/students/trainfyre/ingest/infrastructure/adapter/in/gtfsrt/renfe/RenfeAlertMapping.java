package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfsrt.renfe;

import com.google.transit.realtime.GtfsRealtime.Alert;
import es.codeurjc.students.trainfyre.ingest.domain.IncidenceReported;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfsrt.GtfsAlertMapping;

import java.net.URI;
import java.time.Clock;
import java.util.List;

public class RenfeAlertMapping implements GtfsAlertMapping {

    public static final String PROVIDER = "renfe";
    public static final String DEFAULT_FEED_URL = "https://gtfsrt.renfe.com/alerts.pb";

    public RenfeAlertMapping(Clock clock, String feedUrl) {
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
