package es.codeurjc.students.trainfyre.common.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.util.Locale;
import java.util.Objects;

/**
 * A map, as it is known in the outside world: who publishes it ({@code provider}, e.g. {@code "renfe"}) and how that
 * publisher identifies it ({@code externalId}).
 * <p>
 * Both values are required, stripped and cannot be blank. The provider is case-insensitive, so it is
 * converted to lowercase, and the external id keeps its case.
 */
@ValueObject
public record DataSource(String provider, String externalId) {

    public DataSource {
        provider = requireText(provider, "provider").toLowerCase(Locale.ROOT);
        externalId = requireText(externalId, "external id");
    }

    @Override
    public String toString() {
        return provider + "/" + externalId;
    }

    static String requireText(String value, String fieldName) {
        Objects.requireNonNull(value, fieldName + " should not be null");

        String stripped = value.strip();
        if (stripped.isEmpty()) {
            throw new IllegalArgumentException(fieldName + " should not be empty or blank");
        }
        return stripped;
    }
}
