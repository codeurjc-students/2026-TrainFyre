package es.codeurjc.students.trainfyre.ingest.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;

import java.time.Instant;

/**
 * Deletes, at the instant given, the readings that are not needed any more or do not fit, and tells how many.
 */
public interface PurgeFeedArchiveUseCase extends UseCase<Instant, Integer> {
}
