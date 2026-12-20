package es.codeurjc.students.trainfyre.statistics.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.RunStatisticsCycleCommand;

/**
 * Generates the statistics that are due: the recent days that are over and the weeks, months and years that are over.
 * It can run as often as wanted, because what is already stored is left alone, so it also recovers what an earlier
 * run missed. The result is how many statistics were stored.
 */
public interface RunStatisticsCycleUseCase extends UseCase<RunStatisticsCycleCommand, Integer> { }
