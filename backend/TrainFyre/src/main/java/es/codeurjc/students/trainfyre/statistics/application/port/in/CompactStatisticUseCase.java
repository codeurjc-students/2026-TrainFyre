package es.codeurjc.students.trainfyre.statistics.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.CompactStatisticCommand;
import es.codeurjc.students.trainfyre.statistics.domain.Statistic;

/**
 * @throws IllegalStateException if the period is a day, which is not built from other statistics
 * @throws IllegalArgumentException if there are no statistics inside the period to build it from
 * @throws es.codeurjc.students.trainfyre.statistics.domain.StatisticAlreadyExistsException if the statistic of
 *         the period is already stored
 */
public interface CompactStatisticUseCase extends UseCase<CompactStatisticCommand, Statistic> { }
