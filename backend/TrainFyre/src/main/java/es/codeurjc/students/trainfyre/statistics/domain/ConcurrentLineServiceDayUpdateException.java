package es.codeurjc.students.trainfyre.statistics.domain;

/**
 * The service day of a line was changed by someone else since it was read.
 */
public class ConcurrentLineServiceDayUpdateException extends RuntimeException {

    public ConcurrentLineServiceDayUpdateException(String message) {
        super(message);
    }
}
