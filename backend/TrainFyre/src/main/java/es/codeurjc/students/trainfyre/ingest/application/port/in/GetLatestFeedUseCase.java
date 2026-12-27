package es.codeurjc.students.trainfyre.ingest.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedSource;

import java.util.Optional;

/**
 * Returns the last reading of a source that was kept, as the provider sent it, or empty if there is none.
 */
public interface GetLatestFeedUseCase extends UseCase<FeedSource, Optional<byte[]>> {
}
