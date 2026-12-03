package es.codeurjc.students.trainfyre.ingest.domain;

import java.util.Objects;

public record IncidenceReported(String provider, String externalId, AffectedNetwork affectedNetwork, Occurrence occurrence, Description description, Classification classification) {



    public IncidenceReported {

        Objects.requireNonNull(provider, "provider should not be null");
        if(provider.isBlank()) throw new IllegalArgumentException("provider should not be blank");
        Objects.requireNonNull(externalId, "external id should not be null");
        if(externalId.isBlank()) throw new IllegalArgumentException("external id should not be blank");
        Objects.requireNonNull(affectedNetwork, "affected network should not be null");
        Objects.requireNonNull(occurrence, "occurrence should not be null");
        Objects.requireNonNull(description, "description should not be null");
        Objects.requireNonNull(classification, "classification should not be null");
        ensureInformationalIncidenceIsInstantaneous(classification, occurrence);


    }

    private static void ensureInformationalIncidenceIsInstantaneous(Classification classification, Occurrence occurrence){
        if(classification.severity().equals(Severity.INFORMATIONAL) && !occurrence.isInstantaneous()) throw new IllegalArgumentException("an informational incidence must have Duration.ZERO");
    }

}
