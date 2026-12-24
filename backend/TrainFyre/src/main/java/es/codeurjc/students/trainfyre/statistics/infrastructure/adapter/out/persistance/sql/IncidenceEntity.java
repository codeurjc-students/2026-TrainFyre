package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.statistics.domain.*;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.time.Duration;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

@Entity
@Table(
        name = "incidence",
        uniqueConstraints = @UniqueConstraint(
                name = IncidenceEntity.EXTERNAL_ID_CONSTRAINT,
                columnNames = {"map_provider", "external_id"}
        )
)
@Getter
@NoArgsConstructor(access = lombok.AccessLevel.PROTECTED)
@AllArgsConstructor
public class IncidenceEntity {

    /** Name of the unique constraint on {@code (map_provider, external_id)}, so adapters can recognise its violation. */
    static final String EXTERNAL_ID_CONSTRAINT = "uk_incidence_external_id";

    @Id
    private UUID id;

    @Column(name = "external_id")
    private String externalId;

    @Column(name = "map_provider", nullable = false)
    private String mapProvider;

    @Column(name = "map_external_id", nullable = false)
    private String mapExternalId;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "line_external_ids", nullable = false)
    private List<String> lineExternalIds;

    private ZonedDateTime timestamp;
    private Duration duration;
    private String name;
    private String summary;

    @Enumerated(EnumType.STRING)
    private Severity severity;

    @Enumerated(EnumType.STRING)
    private Cause cause;

    /** When it ends, to find the old ones. The rows inserted without it are never deleted by age. */
    @Column(name = "ends_at")
    private ZonedDateTime endsAt;

    /** When it was last saved, or reported again without changes. */
    @UpdateTimestamp
    @Column(name = "last_reported_at", nullable = false)
    @ColumnDefault("CURRENT_TIMESTAMP")
    private Instant lastReportedAt;

    /** Optimistic locking token. Rows that already exist when the column is added, and the seed, start at 0. */
    @Version
    @Column(nullable = false)
    @ColumnDefault("0")
    private Long version;


    public IncidenceEntity(Incidence incidence){
        AffectedNetwork affectedNetwork = incidence.getAffectedNetwork();
        Occurrence occurrence = incidence.getOccurrence();
        Description description = incidence.getDescription();
        Classification classification = incidence.getClassification();
        this(
                incidence.getId(),
                incidence.getExternalId(),
                affectedNetwork.provider(),
                affectedNetwork.mapExternalId(),
                List.copyOf(affectedNetwork.lineExternalIds()),
                occurrence.timestamp(),
                occurrence.duration(),
                description.name(),
                description.summary(),
                classification.severity(),
                classification.cause(),
                occurrence.endsAt(),
                null,
                incidence.getVersion()
        );
    }

    public Incidence toDomain() {
        return Incidence.reconstitute(
                id,
                version,
                0L,
                new IncidenceDetails(
                        new AffectedNetwork(mapProvider, mapExternalId, List.copyOf(lineExternalIds)),
                        new Occurrence(timestamp, duration),
                        new Description(name, summary),
                        new Classification(severity, cause),
                        externalId
                )
        );
    }

}