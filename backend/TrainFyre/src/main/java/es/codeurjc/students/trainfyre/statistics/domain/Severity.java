package es.codeurjc.students.trainfyre.statistics.domain;

import org.jmolecules.ddd.annotation.ValueObject;

/**
 * Declared from the most to the least serious. An {@code INFORMATIONAL} incidence is a notice
 * that does not affect the service, so the time it lasts is never affected time.
 */
@ValueObject
public enum Severity {
    CRITICAL, HIGH, MODERATE, LOW,  INFORMATIONAL
}
