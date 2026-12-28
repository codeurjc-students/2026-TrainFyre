package es.codeurjc.students.trainfyre.trips.application.port.in;

import es.codeurjc.students.trainfyre.trips.domain.TripUpdate;

/** What a provider says of the trip that has this external id. */
public record ReportedTrip(String externalId, TripUpdate update) {
}
