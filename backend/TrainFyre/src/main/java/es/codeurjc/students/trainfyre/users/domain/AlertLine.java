package es.codeurjc.students.trainfyre.users.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.util.Objects;

/**
 * A line as the users module knows it to send alerts: the id that alert subscriptions use, the id its data provider
 * gives it, and the code riders know it by.
 *
 * @throws NullPointerException if any value is {@code null}
 * @throws IllegalArgumentException if the external id or the code is blank
 */
@ValueObject
public record AlertLine(Long lineId, String externalId, String code) {

    public AlertLine {
        Objects.requireNonNull(lineId, "line id should not be null");
        Objects.requireNonNull(externalId, "external id should not be null");
        Objects.requireNonNull(code, "code should not be null");
        if (externalId.isBlank()) throw new IllegalArgumentException("external id should not be blank");
        if (code.isBlank()) throw new IllegalArgumentException("code should not be blank");
    }
}
