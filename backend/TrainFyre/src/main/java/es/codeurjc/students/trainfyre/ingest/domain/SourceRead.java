package es.codeurjc.students.trainfyre.ingest.domain;

import org.jmolecules.event.annotation.DomainEvent;

import java.time.Instant;
import java.util.Objects;

/**
 * A source of a provider has answered well, whatever it said. It tells "there are no incidences" from "there are no data".
 *
 * @throws NullPointerException if any value is {@code null}
 * @throws IllegalArgumentException if {@code provider} is empty or blank
 */
@DomainEvent
public record SourceRead(String provider, SourceKind kind, Instant readAt) {

    public SourceRead {
        provider = ExternalId.of(provider, "provider");
        Objects.requireNonNull(kind, "kind should not be null");
        Objects.requireNonNull(readAt, "read at should not be null");
    }
}
