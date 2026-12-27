package es.codeurjc.students.trainfyre.ingest.domain.archive;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

/**
 * How long the readings are kept. The positions and the forecasts last the days of detail. A timetable lasts one day more
 * than that since another one replaced it, so the trips of those days can still be compared with the one they followed;
 * the current one of each provider is never deleted. If the rest take more than {@code maxSize} bytes, the oldest ones
 * are deleted before their time.
 *
 * @throws IllegalArgumentException if {@code detailDays} or {@code maxSize} is not positive
 */
@ValueObject
public record FeedRetention(int detailDays, long maxSize) {

    /**
     * The readings that should be deleted at an instant, given all the ones that are kept, in any order.
     */
    public List<FeedReading> expired(Collection<ArchivedFeed> archived, Instant now) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
