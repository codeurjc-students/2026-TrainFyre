package es.codeurjc.students.trainfyre.statistics.domain.event;

import es.codeurjc.students.trainfyre.common.domain.Occurrence;
import es.codeurjc.students.trainfyre.statistics.domain.AffectedNetwork;
import es.codeurjc.students.trainfyre.statistics.domain.Classification;
import es.codeurjc.students.trainfyre.statistics.domain.Description;
import es.codeurjc.students.trainfyre.statistics.domain.Incidence;
import org.jmolecules.event.annotation.DomainEvent;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * An incidence was created or changed, by a data provider or by an administrator, and was saved. The pair
 * {@code incidenceId} and {@code revision} names what a rider would be told about it, so whoever listens can tell a new
 * change from one it has already handled. It says which lines it affects, from {@code start} to {@code end} ({@code end}
 * equals {@code start} for an instantaneous one), and what it is about, with the severity and the cause as the names of
 * their constants. When it is {@code openEnded} nobody has said when it ends: {@code end} is a calculation that moves
 * while the incidence goes on, and each move is published with the same {@code revision}.
 *
 * @throws NullPointerException if any value is {@code null}
 * @throws IllegalArgumentException if {@code revision} is negative or {@code end} is before {@code start}
 */
@DomainEvent
public record IncidenceChanged(UUID incidenceId, long revision, Lines lines, Instant start, Instant end,
                               boolean openEnded, Details details) {

    public IncidenceChanged {
        Objects.requireNonNull(incidenceId, "incidenceId should not be null");
        Objects.requireNonNull(lines, "lines should not be null");
        Objects.requireNonNull(start, "start should not be null");
        Objects.requireNonNull(end, "end should not be null");
        Objects.requireNonNull(details, "details should not be null");
        if (revision < 0) throw new IllegalArgumentException("revision should not be negative");
        if (end.isBefore(start)) throw new IllegalArgumentException("end should not be before start");
    }

    /** The lines of a map, by the external ids of its data provider. The list is copied. */
    public record Lines(String provider, String mapExternalId, List<String> lineExternalIds) {

        public Lines {
            Objects.requireNonNull(provider, "provider should not be null");
            Objects.requireNonNull(mapExternalId, "mapExternalId should not be null");
            lineExternalIds = List.copyOf(Objects.requireNonNull(lineExternalIds, "lineExternalIds should not be null"));
        }
    }

    /** What the incidence is about. */
    public record Details(String name, String summary, String severity, String cause) {

        public Details {
            Objects.requireNonNull(name, "name should not be null");
            Objects.requireNonNull(summary, "summary should not be null");
            Objects.requireNonNull(severity, "severity should not be null");
            Objects.requireNonNull(cause, "cause should not be null");
        }
    }

    /**
     * The event of {@code incidence} once saved.
     *
     * @throws NullPointerException if {@code incidence} is {@code null}
     */
    public static IncidenceChanged of(Incidence incidence) {
        Objects.requireNonNull(incidence, "incidence should not be null");
        AffectedNetwork network = incidence.getAffectedNetwork();
        Occurrence occurrence = incidence.getOccurrence();
        Description description = incidence.getDescription();
        Classification classification = incidence.getClassification();

        return new IncidenceChanged(
                incidence.getId(),
                incidence.getRevision(),
                new Lines(network.map().provider(), network.map().externalId(), network.lineExternalIds()),
                occurrence.timestamp().toInstant(),
                occurrence.endsAt().toInstant(),
                occurrence.openEnded(),
                new Details(description.name(), description.summary(), classification.severity().name(),
                        classification.cause().name())
        );
    }
}
