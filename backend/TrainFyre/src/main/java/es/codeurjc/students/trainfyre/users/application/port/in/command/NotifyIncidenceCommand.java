package es.codeurjc.students.trainfyre.users.application.port.in.command;

import es.codeurjc.students.trainfyre.users.domain.IncidenceSummary;
import org.jmolecules.architecture.cqrs.Command;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Tells the riders concerned about {@code version} of an incidence on some lines of a map, identified by the ids of
 * their data provider, from {@code start} to {@code end}, which is only a calculation when it is {@code openEnded}.
 *
 * @throws NullPointerException if any value is {@code null}
 * @throws IllegalArgumentException if {@code version} is negative or {@code end} is before {@code start}
 */
@Command
public record NotifyIncidenceCommand(UUID incidenceId, long version, IncidenceLines lines, Instant start, Instant end,
                                     boolean openEnded, IncidenceSummary summary) {

    public NotifyIncidenceCommand {
        Objects.requireNonNull(incidenceId, "incidence id should not be null");
        Objects.requireNonNull(lines, "lines should not be null");
        Objects.requireNonNull(start, "start should not be null");
        Objects.requireNonNull(end, "end should not be null");
        Objects.requireNonNull(summary, "summary should not be null");
        if (version < 0) throw new IllegalArgumentException("version should not be negative");
        if (end.isBefore(start)) throw new IllegalArgumentException("end should not be before start");
    }

    /** The lines of a map, by the ids of its data provider. The list is copied. */
    public record IncidenceLines(String provider, String mapExternalId, List<String> lineExternalIds) {

        public IncidenceLines {
            Objects.requireNonNull(provider, "provider should not be null");
            Objects.requireNonNull(mapExternalId, "map external id should not be null");
            lineExternalIds = List.copyOf(Objects.requireNonNull(lineExternalIds, "line external ids should not be null"));
        }
    }
}
