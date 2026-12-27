package es.codeurjc.students.trainfyre.ingest.domain.archive;

import org.jmolecules.ddd.annotation.ValueObject;

import java.util.Objects;

/**
 * Where a reading comes from: each provider publishes each kind of data separately.
 *
 * @throws NullPointerException if any argument is {@code null}
 * @throws IllegalArgumentException if {@code provider} is blank
 */
@ValueObject
public record FeedSource(String provider, FeedKind kind) {

    public FeedSource {
        Objects.requireNonNull(provider, "provider should not be null");
        Objects.requireNonNull(kind, "kind should not be null");
        if (provider.isBlank()) throw new IllegalArgumentException("provider should not be blank");
    }
}
