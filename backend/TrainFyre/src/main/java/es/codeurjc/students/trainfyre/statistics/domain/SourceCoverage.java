package es.codeurjc.students.trainfyre.statistics.domain;

import lombok.Getter;
import org.jmolecules.ddd.annotation.AggregateRoot;
import org.jmolecules.ddd.annotation.Identity;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.SortedSet;
import java.util.TreeSet;

/**
 * The UTC hours of a day in which a source answered well at least once. An hour that is missing has no data, which is not the
 * same as having no incidences.
 */
@AggregateRoot
@Getter
public class SourceCoverage {

    @Identity
    private final SourceCoverageId id;
    private final SortedSet<Integer> hours;

    private SourceCoverage(SourceCoverageId id, Collection<Integer> hours) {
        this.id = Objects.requireNonNull(id, "id should not be null");
        this.hours = new TreeSet<>(hours);
    }

    public static SourceCoverage of(SourceCoverageId id) {
        return new SourceCoverage(id, List.of());
    }

    public static SourceCoverage reconstitute(SourceCoverageId id, Collection<Integer> hours) {
        return new SourceCoverage(id, hours);
    }

    /**
     * @return whether the hour was not noted yet
     * @throws IllegalArgumentException if the reading is of another day
     */
    public boolean noteReading(Instant readAt) {
        ZonedDateTime reading = readAt.atZone(ZoneOffset.UTC);
        if (!reading.toLocalDate().equals(id.date())) throw new IllegalArgumentException("the reading should be of " + id.date());

        return hours.add(reading.getHour());
    }

    public SortedSet<Integer> getHours() {
        return Collections.unmodifiableSortedSet(hours);
    }
}
