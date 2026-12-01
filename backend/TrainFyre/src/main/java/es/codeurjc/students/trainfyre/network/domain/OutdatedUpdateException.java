package es.codeurjc.students.trainfyre.network.domain;

/**
 * Thrown when an operation on a {@link TransportMap} receives an instant earlier than its last update.
 */
public class OutdatedUpdateException extends IllegalArgumentException {

    public OutdatedUpdateException(String message) {
        super(message);
    }
}
