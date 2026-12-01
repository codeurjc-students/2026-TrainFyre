package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.statistics.domain.Cause;
import es.codeurjc.students.trainfyre.statistics.domain.Classification;
import es.codeurjc.students.trainfyre.statistics.domain.Severity;

/**
 * The severity and cause of an incidence, as they travel in a request.
 */
public record ClassificationRequest(Severity severity, Cause cause) {

    public Classification toDomain() {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
