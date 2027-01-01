package es.codeurjc.students.trainfyre.statistics.domain;

import org.jmolecules.ddd.annotation.ValueObject;

/**
 * Declared from the most to the least serious:
 * <ul>
 *   <li>{@code CRITICAL}: the whole line does not run;</li>
 *   <li>{@code HIGH}: a part of the line does not run, or a bus replaces it;</li>
 *   <li>{@code MODERATE}: the line runs, with delays, detours or some trip less;</li>
 *   <li>{@code LOW}: a nuisance that does not stop the service, such as a lift that does not work;</li>
 *   <li>{@code INFORMATIONAL}: a notice that does not affect the service, so the time it lasts is never affected time.</li>
 * </ul>
 */
@ValueObject
public enum Severity {
    CRITICAL, HIGH, MODERATE, LOW,  INFORMATIONAL
}
