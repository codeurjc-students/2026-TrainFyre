package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web;

import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Translates the errors of the incidence controller into problem details.
 */
@RestControllerAdvice(assignableTypes = IncidenceController.class)
public class IncidenceExceptionHandler {

    public ProblemDetail handleNotFound(java.util.NoSuchElementException exception) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public ProblemDetail handleInvalidValue(IllegalArgumentException exception) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
