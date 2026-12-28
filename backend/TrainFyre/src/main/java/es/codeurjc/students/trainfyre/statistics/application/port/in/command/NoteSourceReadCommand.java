package es.codeurjc.students.trainfyre.statistics.application.port.in.command;

import es.codeurjc.students.trainfyre.statistics.domain.SourceKind;
import org.jmolecules.architecture.cqrs.Command;

import java.time.Instant;

/** A source of a provider that has answered well at an instant. */
@Command
public record NoteSourceReadCommand(String provider, SourceKind kind, Instant readAt) {
}
