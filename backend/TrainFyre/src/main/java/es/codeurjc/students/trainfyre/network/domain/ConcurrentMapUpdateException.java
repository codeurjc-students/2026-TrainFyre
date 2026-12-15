package es.codeurjc.students.trainfyre.network.domain;

/**
 * Thrown when a {@link TransportMap} is saved after another transaction has changed it since it was loaded.
 */
public class ConcurrentMapUpdateException extends RuntimeException {

    public ConcurrentMapUpdateException(String message) {
        super(message);
    }
}
