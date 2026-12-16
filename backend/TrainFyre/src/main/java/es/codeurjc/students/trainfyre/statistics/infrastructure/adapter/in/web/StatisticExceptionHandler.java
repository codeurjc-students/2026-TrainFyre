package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web;

import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.NoSuchElementException;

@RestControllerAdvice(assignableTypes = StatisticController.class)
public class StatisticExceptionHandler {

    public ProblemDetail handleNotFound(NoSuchElementException exception) {
        throw new UnsupportedOperationException("not implemented yet");
    }

    public ProblemDetail handleInvalidValue(IllegalArgumentException exception) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
