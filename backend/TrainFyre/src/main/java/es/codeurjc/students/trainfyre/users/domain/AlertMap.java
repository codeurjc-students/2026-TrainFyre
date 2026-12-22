package es.codeurjc.students.trainfyre.users.domain;

import org.jmolecules.ddd.annotation.AggregateRoot;
import org.jmolecules.ddd.annotation.Identity;

import java.time.ZoneId;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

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

    /**
     * The lines of this map with the given external ids, in that order; the ids that this map does not have are left
     * out.
     *
     * @throws NullPointerException if {@code externalIds} is {@code null}
     */
    public List<AlertLine> linesWithExternalIds(Collection<String> externalIds) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
