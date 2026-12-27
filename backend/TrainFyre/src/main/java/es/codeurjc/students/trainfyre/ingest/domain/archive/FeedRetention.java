package es.codeurjc.students.trainfyre.ingest.domain.archive;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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

    public FeedRetention {
        if (detailDays <= 0) throw new IllegalArgumentException("detailDays should be positive");
        if (maxSize <= 0) throw new IllegalArgumentException("maxSize should be positive");
    }

    /**
     * The readings that should be deleted at an instant, given all the ones that are kept, in any order.
     */
    public List<FeedReading> expired(Collection<ArchivedFeed> archived, Instant now) {
        List<ArchivedFeed> oldestFirst = archived.stream()
                .sorted(Comparator.comparing(feed -> feed.reading().readAt()))
                .toList();
        Map<FeedReading, Instant> deadlines = deadlinesOf(oldestFirst);

        List<FeedReading> expired = new ArrayList<>();
        List<ArchivedFeed> kept = new ArrayList<>();
        for (ArchivedFeed feed : oldestFirst) {
            Instant deadline = deadlines.get(feed.reading());
            if (deadline != null && deadline.isBefore(now)) expired.add(feed.reading());
            else kept.add(feed);
        }

        long size = kept.stream().mapToLong(ArchivedFeed::size).sum();
        for (ArchivedFeed feed : kept) {
            if (size > maxSize && deadlines.containsKey(feed.reading())) {
                expired.add(feed.reading());
                size -= feed.size();
            }
        }

        return expired;
    }

    /** Until when each reading is useful. The current timetables have no deadline. */
    private Map<FeedReading, Instant> deadlinesOf(List<ArchivedFeed> oldestFirst) {
        Map<FeedReading, Instant> deadlines = new HashMap<>();
        Map<FeedSource, FeedReading> currentTimetables = new HashMap<>();
        for (ArchivedFeed feed : oldestFirst) {
            FeedReading reading = feed.reading();
            if (reading.source().kind() == FeedKind.TIMETABLE) {
                FeedReading replaced = currentTimetables.put(reading.source(), reading);
                if (replaced != null) deadlines.put(replaced, reading.readAt().plus(Duration.ofDays(detailDays + 1L)));
            } else {
                deadlines.put(reading, reading.readAt().plus(Duration.ofDays(detailDays)));
            }
        }

        return deadlines;
    }
}
