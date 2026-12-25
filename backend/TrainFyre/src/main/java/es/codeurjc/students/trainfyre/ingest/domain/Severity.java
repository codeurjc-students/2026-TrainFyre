package es.codeurjc.students.trainfyre.ingest.domain;

import org.jmolecules.ddd.annotation.ValueObject;

/**
 * Declared from the most to the least serious. An {@code INFORMATIONAL} incidence is a notice
 * that does not affect the service.
 */
@ValueObject
public enum Severity {
    CRITICAL, HIGH, MODERATE, LOW,  INFORMATIONAL
}
