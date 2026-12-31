package es.codeurjc.students.trainfyre.statistics.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetPunctualityQuery;
import es.codeurjc.students.trainfyre.statistics.domain.PunctualityReport;

/**
 * @throws java.util.NoSuchElementException if the map does not exist or does not have the line
 */
public interface GetPunctualityUseCase extends UseCase<GetPunctualityQuery, PunctualityReport> { }
