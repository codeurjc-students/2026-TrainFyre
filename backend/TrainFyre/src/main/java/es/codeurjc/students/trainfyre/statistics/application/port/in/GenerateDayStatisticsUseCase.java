package es.codeurjc.students.trainfyre.statistics.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.GenerateDayStatisticsCommand;

/**
 * Computes and stores the statistics of a day for a map and for each of its lines, and returns how many were stored.
 * The ones that already exist are left as they are.
 *
 * @throws java.util.NoSuchElementException if there is no active tracked map with the id
 */
public interface GenerateDayStatisticsUseCase extends UseCase<GenerateDayStatisticsCommand, Integer> { }
