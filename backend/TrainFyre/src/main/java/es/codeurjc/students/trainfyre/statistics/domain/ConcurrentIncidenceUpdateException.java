package es.codeurjc.students.trainfyre.statistics.domain;

/**
 * Thrown when an incidence is saved after another transaction has changed it since it was loaded.
 */
public class ConcurrentIncidenceUpdateException extends RuntimeException {

    public ConcurrentIncidenceUpdateException(String message) {
        super(message);
    }
}
