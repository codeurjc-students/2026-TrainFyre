package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt;

import com.google.transit.realtime.GtfsRealtime.FeedMessage;
import es.codeurjc.students.trainfyre.ingest.domain.TripReport;

import java.util.List;
import java.util.Map;

final class GtfsTripReports {

    private GtfsTripReports() {
    }

    static Map<String, List<TripReport>> byMap(FeedMessage feed, GtfsTripMapping mapping) {
        return Map.of();
    }
}
