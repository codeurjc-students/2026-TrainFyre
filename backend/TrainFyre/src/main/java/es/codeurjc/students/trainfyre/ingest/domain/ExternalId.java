package es.codeurjc.students.trainfyre.ingest.domain;

import java.util.Objects;

/** The rule that the ids of a provider share: they are stripped and never empty. */
final class ExternalId {

    private ExternalId() {
    }

    /**
     * @throws NullPointerException if {@code id} is {@code null}
     * @throws IllegalArgumentException if it is empty or blank
     */
    static String of(String id, String name) {
        String stripped = Objects.requireNonNull(id, name + " should not be null").strip();
        if (stripped.isEmpty()) throw new IllegalArgumentException(name + " should not be empty or blank");

        return stripped;
    }
}
