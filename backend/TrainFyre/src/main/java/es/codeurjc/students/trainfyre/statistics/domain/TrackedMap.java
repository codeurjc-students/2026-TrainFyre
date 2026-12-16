package es.codeurjc.students.trainfyre.statistics.domain;

import org.jmolecules.ddd.annotation.AggregateRoot;
import org.jmolecules.ddd.annotation.Identity;

import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@AggregateRoot
public record TrackedMap(@Identity UUID mapId, String provider, String externalId, ZoneId timezone, List<TrackedLine> lines, boolean active) {

    public static TrackedMap of(UUID mapId, String provider, String externalId, ZoneId timezone, List<TrackedLine> lines) {
        throw new UnsupportedOperationException("not implemented yet");
    }

    public Optional<Long> lineIdOf(String lineExternalId) {
        throw new UnsupportedOperationException("not implemented yet");
    }

    public TrackedMap removed() {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
