package es.codeurjc.students.trainfyre.users.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.ZoneId;
import java.util.List;
import java.util.Objects;

/**
 * The lines an alert talks about: the name and the time zone of their map, and the codes riders know them by.
 *
 * @throws NullPointerException if any value is {@code null}
 * @throws IllegalArgumentException if there are no codes
 */
@ValueObject
public record AlertedLines(String mapName, ZoneId timezone, List<String> codes) {

    public AlertedLines {
        Objects.requireNonNull(mapName, "map name should not be null");
        Objects.requireNonNull(timezone, "timezone should not be null");
        codes = List.copyOf(Objects.requireNonNull(codes, "codes should not be null"));
        if (codes.isEmpty()) throw new IllegalArgumentException("codes should not be empty");
    }
}
