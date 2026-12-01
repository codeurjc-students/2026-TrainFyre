package es.codeurjc.students.trainfyre.images.infrastructure.adapter.in.web;

import org.springframework.http.ProblemDetail;

/**
 * Translates the errors of the avatar controller into problem details.
 */
public class ImageExceptionHandler {

    public ProblemDetail handleAccessDenied(RuntimeException exception) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public ProblemDetail handleAvatarNotFound() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public ProblemDetail handleInvalidFile(IllegalArgumentException exception) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public ProblemDetail handleMissingFile() {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
