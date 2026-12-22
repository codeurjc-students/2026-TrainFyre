package es.codeurjc.students.trainfyre.users.application.port.out;

import org.jmolecules.architecture.hexagonal.SecondaryPort;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;

/**
 * Which users were already told about each version of an incidence, so the same change is never sent twice.
 */
@SecondaryPort
public interface AlertLogPort {

    /** Those of {@code userIds} already told about {@code version} of the incidence. */
    Set<UUID> alreadyAlerted(UUID incidenceId, long version, Collection<UUID> userIds);

    /** Notes that {@code userIds} have been told about {@code version} of the incidence. */
    void record(UUID incidenceId, long version, Collection<UUID> userIds);
}
