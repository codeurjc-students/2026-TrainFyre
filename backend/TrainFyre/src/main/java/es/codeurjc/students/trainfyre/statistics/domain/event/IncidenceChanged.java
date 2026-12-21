package es.codeurjc.students.trainfyre.statistics.domain.event;

import es.codeurjc.students.trainfyre.statistics.domain.Incidence;
import org.jmolecules.event.annotation.DomainEvent;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * An incidence was created or really changed, by a data provider or by an administrator, and was saved with
 * {@code version}; the pair {@code incidenceId} and {@code version} names that state, so whoever listens can tell a
 * new change from one it has already handled. It says which lines it affects, from {@code start} to {@code end}
 * ({@code end} equals {@code start} for an instantaneous one), and what it is about, with the severity and the cause
 * as the names of their constants.
 *
 * @throws NullPointerException if any value is {@code null}
 * @throws IllegalArgumentException if {@code version} is negative or {@code end} is before {@code start}
 */
@DomainEvent
public record IncidenceChanged(UUID incidenceId, long version, Lines lines, Instant start, Instant end,
                               Details details) {

    /** The lines of a map, by the external ids of its data provider. The list is copied. */
    public record Lines(String provider, String mapExternalId, List<String> lineExternalIds) {
    }

    /** What the incidence is about. */
    public record Details(String name, String summary, String severity, String cause) {
    }

    /**
     * The event of {@code incidence} once saved with {@code version}.
     *
     * @throws NullPointerException if {@code incidence} is {@code null}
     */
    public static IncidenceChanged of(Incidence incidence, long version) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
