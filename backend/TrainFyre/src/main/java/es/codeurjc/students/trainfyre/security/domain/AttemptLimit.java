package es.codeurjc.students.trainfyre.security.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.Duration;

/**
 * How many attempts of something are accepted in a period, which begins with the first of them. The {@code name} tells
 * its attempts from the ones of other limits.
 *
 * @throws NullPointerException if {@code name} or {@code period} are {@code null}
 * @throws IllegalArgumentException if {@code maxAttempts} or {@code period} are not positive
 */
@ValueObject
public record AttemptLimit(String name, int maxAttempts, Duration period) {
}
