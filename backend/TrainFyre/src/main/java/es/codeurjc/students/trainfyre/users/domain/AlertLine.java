package es.codeurjc.students.trainfyre.users.domain;

import org.jmolecules.ddd.annotation.ValueObject;

/**
 * A line as the users module knows it to send alerts: the id that alert subscriptions use, the id its data provider
 * gives it, and the code riders know it by.
 *
 * @throws NullPointerException if any value is {@code null}
 * @throws IllegalArgumentException if the external id or the code is blank
 */
@ValueObject
public record AlertLine(Long lineId, String externalId, String code) {
}
