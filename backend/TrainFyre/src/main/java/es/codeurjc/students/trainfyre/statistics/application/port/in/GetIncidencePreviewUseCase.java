package es.codeurjc.students.trainfyre.statistics.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetIncidencePreviewQuery;
import es.codeurjc.students.trainfyre.statistics.domain.IncidencePreview;

/**
 * @throws java.util.NoSuchElementException if no incidence has the id
 */
public interface GetIncidencePreviewUseCase extends UseCase<GetIncidencePreviewQuery, IncidencePreview> { }
