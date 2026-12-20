package es.codeurjc.students.trainfyre.statistics.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.CreateStatisticCommand;
import es.codeurjc.students.trainfyre.statistics.domain.Statistic;

/**
 * @throws es.codeurjc.students.trainfyre.statistics.domain.StatisticAlreadyExistsException if a statistic with the
 *         key is already stored
 */
public interface CreateStatisticUseCase extends UseCase<CreateStatisticCommand, Statistic> { }
