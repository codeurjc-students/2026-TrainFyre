package es.codeurjc.students.trainfyre.users.domain;

import org.jmolecules.ddd.annotation.AggregateRoot;
import org.jmolecules.ddd.annotation.Identity;

import java.time.ZoneId;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * The copy that the users module keeps of a map of the network module, with what it needs to tell riders about an
 * incidence without asking that module: its provider and external id, its name, its time zone and its lines. The
 * lines are copied, and no two share a line id or an external id.
 *
 * @throws NullPointerException if any value, or any line, is {@code null}
 * @throws IllegalArgumentException if the provider, the external id or the name is blank, or two lines share a line
 *                                  id or an external id
 */
@AggregateRoot
public record AlertMap(@Identity UUID mapId, String provider, String externalId, String name, ZoneId timezone,
                       List<AlertLine> lines) {

    public AlertMap {
        Objects.requireNonNull(mapId, "map id should not be null");
        requireText(provider, "provider");
        requireText(externalId, "external id");
        requireText(name, "name");
        Objects.requireNonNull(timezone, "timezone should not be null");
        lines = List.copyOf(Objects.requireNonNull(lines, "lines should not be null"));
        requireDistinct(lines);
    }

    /**
     * The lines of this map with the given external ids, in that order; the ids that this map does not have are left
     * out.
     *
     * @throws NullPointerException if {@code externalIds} is {@code null}
     */
    public List<AlertLine> linesWithExternalIds(Collection<String> externalIds) {
        Objects.requireNonNull(externalIds, "external ids should not be null");
        Map<String, AlertLine> byExternalId = lines.stream()
                .collect(Collectors.toMap(AlertLine::externalId, Function.identity()));

        return externalIds.stream().map(byExternalId::get).filter(Objects::nonNull).toList();
    }

    private static void requireText(String value, String name) {
        Objects.requireNonNull(value, name + " should not be null");
        if (value.isBlank()) throw new IllegalArgumentException(name + " should not be blank");
    }

    private static void requireDistinct(List<AlertLine> lines) {
        Set<Long> lineIds = new HashSet<>();
        Set<String> externalIds = new HashSet<>();
        for (AlertLine line : lines) {
            if (!lineIds.add(line.lineId())) throw new IllegalArgumentException("line ids should not be repeated");
            if (!externalIds.add(line.externalId())) throw new IllegalArgumentException("line external ids should not be repeated");
        }
    }
}
