package es.codeurjc.students.trainfyre.statistics.application.port.in.command;

import org.jmolecules.architecture.cqrs.Command;

import java.time.LocalDate;
import java.util.UUID;

@Command
public record GenerateDayStatisticsCommand(UUID mapId, LocalDate day) {
}
