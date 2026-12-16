package es.codeurjc.students.trainfyre.statistics.application.port.in.query;

import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;
import org.jmolecules.architecture.cqrs.QueryModel;

@QueryModel
public record GetStatisticQuery(StatisticKey key) {
}
