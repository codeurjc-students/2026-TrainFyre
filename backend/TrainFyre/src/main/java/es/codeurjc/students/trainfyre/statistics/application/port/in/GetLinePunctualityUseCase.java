package es.codeurjc.students.trainfyre.statistics.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetLinePunctualityQuery;
import es.codeurjc.students.trainfyre.statistics.domain.PunctualityReport;

import java.util.List;

/**
 * Tells how the trips of every line of a map arrived, also of the ones that had none.
 *
 * @throws java.util.NoSuchElementException if the map does not exist
 */
public interface GetLinePunctualityUseCase extends UseCase<GetLinePunctualityQuery, List<PunctualityReport>> { }
