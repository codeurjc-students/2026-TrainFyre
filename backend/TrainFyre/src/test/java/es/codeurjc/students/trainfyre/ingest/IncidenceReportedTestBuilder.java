package es.codeurjc.students.trainfyre.ingest;

import es.codeurjc.students.trainfyre.ingest.domain.AffectedNetwork;
import es.codeurjc.students.trainfyre.ingest.domain.Cause;
import es.codeurjc.students.trainfyre.ingest.domain.Classification;
import es.codeurjc.students.trainfyre.ingest.domain.Description;
import es.codeurjc.students.trainfyre.ingest.domain.IncidenceReported;
import es.codeurjc.students.trainfyre.ingest.domain.Occurrence;
import es.codeurjc.students.trainfyre.ingest.domain.Severity;

import java.time.Duration;
import java.time.ZonedDateTime;
import java.util.List;

public class IncidenceReportedTestBuilder {

    private String provider = "renfe";
    private String externalId = "ext-1";
    private AffectedNetwork affectedNetwork = new AffectedNetwork("map-1", List.of("line-1", "line-2"));
    private Occurrence occurrence = new Occurrence(ZonedDateTime.parse("2026-01-01T10:00:00Z"), Duration.ofMinutes(30));
    private Description description = new Description("Train failure", "The train's engine has broken down and won't start.");
    private Classification classification = new Classification(Severity.MODERATE, Cause.MEDICAL_EMERGENCY);

    public static IncidenceReportedTestBuilder anIncidenceReported() {
        return new IncidenceReportedTestBuilder();
    }

    public IncidenceReportedTestBuilder withProvider(String provider) {
        this.provider = provider;
        return this;
    }

    public IncidenceReportedTestBuilder withExternalId(String externalId) {
        this.externalId = externalId;
        return this;
    }

    public IncidenceReportedTestBuilder withAffectedNetwork(AffectedNetwork affectedNetwork) {
        this.affectedNetwork = affectedNetwork;
        return this;
    }

    public IncidenceReportedTestBuilder withOccurrence(Occurrence occurrence) {
        this.occurrence = occurrence;
        return this;
    }

    public IncidenceReportedTestBuilder withDescription(Description description) {
        this.description = description;
        return this;
    }

    public IncidenceReportedTestBuilder withClassification(Classification classification) {
        this.classification = classification;
        return this;
    }

    public IncidenceReported build() {
        return new IncidenceReported(provider, externalId, affectedNetwork, occurrence, description, classification);
    }
}
