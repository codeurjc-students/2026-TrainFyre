package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.statistics.domain.Cause;
import es.codeurjc.students.trainfyre.statistics.domain.Classification;
import es.codeurjc.students.trainfyre.statistics.domain.Severity;

public record ClassificationResponse(Severity severity, Cause cause) {

    public static ClassificationResponse from(Classification classification) {
        return new ClassificationResponse(classification.severity(), classification.cause());
    }
}
