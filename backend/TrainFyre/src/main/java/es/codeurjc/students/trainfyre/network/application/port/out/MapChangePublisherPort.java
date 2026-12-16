package es.codeurjc.students.trainfyre.network.application.port.out;

import es.codeurjc.students.trainfyre.network.domain.event.TransportMapRemoved;
import es.codeurjc.students.trainfyre.network.domain.event.TransportMapSynchronized;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

/**
 * Tells the rest of the system that a map exists as described or that it no longer exists.
 */
@SecondaryPort
public interface MapChangePublisherPort {

    /**
     * Failures of whoever receives the event are not caught here: they reach the caller.
     *
     * @throws NullPointerException if {@code event} is {@code null}
     */
    void publishSynchronized(TransportMapSynchronized event);

    /**
     * Failures of whoever receives the event are not caught here: they reach the caller.
     *
     * @throws NullPointerException if {@code event} is {@code null}
     */
    void publishRemoved(TransportMapRemoved event);
}
