package es.codeurjc.students.trainfyre.statistics.application.port.out;

import es.codeurjc.students.trainfyre.statistics.domain.event.IncidenceChanged;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

/**
 * Tells the other modules that an incidence was created or really changed.
 */
@SecondaryPort
public interface IncidenceChangePublisherPort {

    void publish(IncidenceChanged event);
}
