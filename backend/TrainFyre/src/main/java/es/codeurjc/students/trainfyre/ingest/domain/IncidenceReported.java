package es.codeurjc.students.trainfyre.ingest.domain;

import es.codeurjc.students.trainfyre.common.domain.Occurrence;

import org.jmolecules.event.annotation.DomainEvent;

import java.util.Objects;

/**
 * A data provider has reported an incidence. It carries the whole incidence, so whoever listens decides
 * whether it is new or a change of one it already has, using {@code provider} and {@code externalId}. Unlike
 * the incidences of the statistics module, the external id is required: without it the report cannot be matched.
 * An {@code INFORMATIONAL} report is instantaneous: its duration must be zero.
 *
 * @throws NullPointerException if any value is {@code null}
 * @throws IllegalArgumentException if {@code provider} or {@code externalId} is blank, or an informational report has a duration
 */
@DomainEvent
public record IncidenceReported(
        String provider,
        String externalId,
        AffectedNetwork affectedNetwork,
        Occurrence occurrence,
        Description description,
        Classification classification
) {

    public IncidenceReported {
        Objects.requireNonNull(provider, "provider should not be null");
        if (provider.isBlank()) throw new IllegalArgumentException("provider should not be blank");
        Objects.requireNonNull(externalId, "external id should not be null");
        if (externalId.isBlank()) throw new IllegalArgumentException("external id should not be blank");
        Objects.requireNonNull(affectedNetwork, "affected network should not be null");
        Objects.requireNonNull(occurrence, "occurrence should not be null");
        Objects.requireNonNull(description, "description should not be null");
        Objects.requireNonNull(classification, "classification should not be null");
        ensureInformationalReportIsInstantaneous(classification, occurrence);
    }

    private static void ensureInformationalReportIsInstantaneous(Classification classification, Occurrence occurrence) {
        if (classification.severity() == Severity.INFORMATIONAL && !occurrence.isInstantaneous()) {
            throw new IllegalArgumentException("an informational incidence must have Duration.ZERO");
        }
    }
}
