package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.statistics.domain.Description;

/**
 * The name and summary of an incidence, as they travel in a request.
 */
public record DescriptionRequest(String name, String summary) {

    public Description toDomain() {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
