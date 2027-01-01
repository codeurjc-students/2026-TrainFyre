package es.codeurjc.students.trainfyre.statistics;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.common.domain.Occurrence;
import es.codeurjc.students.trainfyre.statistics.domain.*;

import java.time.Duration;
import java.time.ZonedDateTime;
import java.util.List;

public class IncidenceTestBuilder {

    private AffectedNetwork affectedNetwork = new AffectedNetwork(new DataSource("renfe", "map-1"), List.of("line-1", "line-2", "line-3"));

    private Occurrence occurrence =
            new Occurrence(
                    ZonedDateTime.parse("2026-01-01T10:00:00Z"),
                    Duration.ofMinutes(30)
            );

    private Description description =
            new Description(
                    "Train failure",
                    "The train's engine has broken down and won't start."
            );

    private String externalId;

    private Long version;

    private long revision;

    private boolean dismissed;

    private Classification classification =
            new Classification(
                    Severity.MODERATE,
                    Cause.MEDICAL_EMERGENCY
            );

    public static IncidenceTestBuilder anIncidence() {
        return new IncidenceTestBuilder();
    }

    public IncidenceTestBuilder withAffectedNetwork(
            AffectedNetwork affectedNetwork
    ) {
        this.affectedNetwork = affectedNetwork;
        return this;
    }

    public IncidenceTestBuilder withOccurrence(Occurrence occurrence) {
        this.occurrence = occurrence;
        return this;
    }

    public IncidenceTestBuilder withDescription(Description description) {
        this.description = description;
        return this;
    }

    public IncidenceTestBuilder withClassification(
            Classification classification
    ) {
        this.classification = classification;
        return this;
    }

    public IncidenceTestBuilder withExternalId(String externalId) {
        this.externalId = externalId;
        return this;
    }

    /** Builds an incidence as if it had been loaded from the database with that version. */
    public IncidenceTestBuilder withVersion(Long version) {
        this.version = version;
        return this;
    }

    /** The revision of an incidence loaded from the database: it needs a version too. */
    public IncidenceTestBuilder withRevision(long revision) {
        this.revision = revision;
        return this;
    }

    /** An incidence that an administrator dismissed: it needs a version too. */
    public IncidenceTestBuilder dismissed() {
        this.dismissed = true;
        return this;
    }

    public IncidenceDetails details() {
        return new IncidenceDetails(affectedNetwork, occurrence, description, classification, externalId);
    }

    public Incidence build() {
        if (version != null) {
            return Incidence.reconstitute(java.util.UUID.randomUUID(), version, revision, dismissed, details());
        }

        return Incidence.createIncidence(details());
    }

    /** Changes only the description of an incidence, as an administrator does. */
    public static void describe(Incidence incidence, Description description) {
        IncidenceDetails details = incidence.getIncidenceDetails();
        incidence.changeDetails(new IncidenceDetails(
                details.affectedNetwork(), details.occurrence(), description, details.classification(), details.externalId()));
    }

    public static AffectedNetwork generateDefaultAffectedNetwork() {
        return new AffectedNetwork(new DataSource("renfe", "map-1"), List.of("line-1", "line-2", "line-3"));
    }
    public static Occurrence generateDefaultOccurrence() {
        return new Occurrence(
                ZonedDateTime.parse("2026-01-01T10:00:00Z"),
                Duration.ofMinutes(30)
        );
    }
    public static Description generateDefaultDescription() {
        return new Description(
                "Train failure",
                "The train's engine has broken down and won't start."
        );
    }
    public static Classification generateDefaultClassification() {
        return new Classification(
                Severity.MODERATE,
                Cause.MEDICAL_EMERGENCY
        );
    }
}
