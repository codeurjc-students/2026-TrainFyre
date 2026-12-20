package es.codeurjc.students.trainfyre.statistics.domain;

/**
 * Thrown when a statistic is saved with the key of another one. Statistics are only inserted, never replaced.
 */
public class StatisticAlreadyExistsException extends RuntimeException {

    public StatisticAlreadyExistsException(String message) {
        super(message);
    }
}
