package es.codeurjc.students.trainfyre.statistics.application.port.out;

import es.codeurjc.students.trainfyre.common.DeletePort;
import es.codeurjc.students.trainfyre.common.EntityPort;
import es.codeurjc.students.trainfyre.common.PaginatedPort;
import es.codeurjc.students.trainfyre.statistics.domain.Incidence;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

import java.util.Optional;
import java.util.UUID;

@SecondaryPort
public interface IncidencePort extends EntityPort<Incidence, UUID>, DeletePort<UUID>, PaginatedPort<Incidence> {

    /**
     * Finds the incidence that a data provider identifies with the given external id.
     *
     * @return the incidence, or empty if the provider has none with that external id
     * @throws NullPointerException if {@code provider} or {@code externalId} is {@code null}
     */
    Optional<Incidence> findByExternalId(String provider, String externalId);
}
