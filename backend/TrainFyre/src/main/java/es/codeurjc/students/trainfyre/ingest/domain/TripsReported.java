package es.codeurjc.students.trainfyre.ingest.domain;

import org.jmolecules.event.annotation.DomainEvent;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * A data provider has said where the trips of a map are, or when it expects them, at an instant. It only carries what that
 * reading says: a trip that is not in it has not changed. A reading that is lost does not come back. The list is copied.
 *
 * @throws NullPointerException if any value, or any report, is {@code null}
 * @throws IllegalArgumentException if an id is empty or blank
 */
@DomainEvent
public record TripsReported(String provider, String mapExternalId, Instant observedAt, List<TripReport> reports) {

    public TripsReported {
        provider = ExternalId.of(provider, "provider");
        mapExternalId = ExternalId.of(mapExternalId, "map external id");
        Objects.requireNonNull(observedAt, "observed at should not be null");
        reports = List.copyOf(Objects.requireNonNull(reports, "reports should not be null"));
    }
}
