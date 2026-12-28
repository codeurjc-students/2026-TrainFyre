package es.codeurjc.students.trainfyre.trips.domain;

/**
 * Thrown when a trip is saved or deleted after another transaction has changed it since it was loaded.
 */
public class ConcurrentTripUpdateException extends RuntimeException {

    public ConcurrentTripUpdateException(String message) {
        super(message);
    }
}
