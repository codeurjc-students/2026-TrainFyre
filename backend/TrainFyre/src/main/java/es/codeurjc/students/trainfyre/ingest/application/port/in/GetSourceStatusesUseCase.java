package es.codeurjc.students.trainfyre.ingest.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.query.GetSourceStatusesQuery;
import es.codeurjc.students.trainfyre.ingest.domain.status.SourceStatus;

import java.util.List;

/**
 * Returns the status of every source that has been read, in order of provider and kind.
 */
public interface GetSourceStatusesUseCase extends UseCase<GetSourceStatusesQuery, List<SourceStatus>> {
}
