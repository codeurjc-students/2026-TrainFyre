package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.network.domain.Stop;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/** A stop as the API shows it. The station is {@code null} if the provider does not group its stops. */
public record StopResponse(String externalId, String stationExternalId, String name, double latitude, double longitude) {

    private static StopResponse from(Stop stop) {
        return new StopResponse(
                stop.externalId(), stop.stationExternalId(), stop.name(), stop.location().latitude(), stop.location().longitude());
    }

    /** Sorts them by external id, in natural order, so the response does not depend on how the stops are stored. */
    static List<StopResponse> fromAll(Collection<Stop> stops) {
        return stops.stream()
                .map(StopResponse::from)
                .sorted(Comparator.comparing(StopResponse::externalId, NaturalOrder.COMPARATOR))
                .toList();
    }
}
