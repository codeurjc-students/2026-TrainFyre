package es.codeurjc.students.trainfyre.statistics.application.port.in;

import es.codeurjc.students.trainfyre.common.PagedResponse;
import es.codeurjc.students.trainfyre.common.UseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetAllIncidencesPaginatedQuery;
import es.codeurjc.students.trainfyre.statistics.domain.Incidence;

/**
 * One page of incidences, in a stable order that is not chronological: they are sorted by id.
 */
public interface GetAllIncidencesPaginatedUseCase extends UseCase<GetAllIncidencesPaginatedQuery, PagedResponse<Incidence>> {
}
