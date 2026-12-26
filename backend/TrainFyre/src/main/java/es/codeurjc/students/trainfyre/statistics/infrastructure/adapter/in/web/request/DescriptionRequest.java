package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.statistics.domain.Description;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * The name and summary of an incidence, as they travel in a request.
 */
public record DescriptionRequest(
        @NotBlank
        @Size(max = IncidenceConstraints.TEXT_MAX_LENGTH)
        String name,

        @NotBlank
        @Size(max = IncidenceConstraints.SUMMARY_MAX_LENGTH)
        String summary
) {

    public Description toDomain() {
        return new Description(name, summary);
    }
}
