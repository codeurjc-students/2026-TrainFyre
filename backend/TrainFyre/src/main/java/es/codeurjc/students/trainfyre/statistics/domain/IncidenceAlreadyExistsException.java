package es.codeurjc.students.trainfyre.statistics.domain;

/**
 * Thrown when an incidence is saved with the external id of another incidence of the same provider.
 */
public class IncidenceAlreadyExistsException extends RuntimeException {

    public IncidenceAlreadyExistsException(String message) {
        super(message);
    }
}
