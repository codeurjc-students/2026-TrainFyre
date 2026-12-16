package es.codeurjc.students.trainfyre.statistics.application.port.in.query;

import es.codeurjc.students.trainfyre.statistics.domain.Granularity;
import org.jmolecules.architecture.cqrs.QueryModel;

import java.time.LocalDate;
import java.util.UUID;

@QueryModel
public record GetLineStatisticsQuery(UUID mapId, Granularity granularity, LocalDate date) {
}
