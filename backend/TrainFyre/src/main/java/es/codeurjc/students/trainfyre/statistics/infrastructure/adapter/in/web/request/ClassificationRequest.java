package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.statistics.domain.Cause;
import es.codeurjc.students.trainfyre.statistics.domain.Classification;
import es.codeurjc.students.trainfyre.statistics.domain.Severity;
import jakarta.validation.constraints.NotNull;

/**
 * The severity and cause of an incidence, as they travel in a request.
 */
public record ClassificationRequest(@NotNull Severity severity, @NotNull Cause cause) {

    public Classification toDomain() {
        return new Classification(severity, cause);
    }
}
