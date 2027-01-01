package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.common.domain.Occurrence;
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
import java.time.ZoneId;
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

    /** The zone of the start, because the timestamps of the database only keep the instant. */
    @Column(name = "zone_id", nullable = false, length = 64)
    @ColumnDefault("'UTC'")
    private String zoneId;
    private Duration duration;

    /** Nobody has said when it ends, so the duration is a calculation. */
    @Column(name = "open_ended", nullable = false)
    @ColumnDefault("false")
    private boolean openEnded;
    private String name;
    @Column(length = 2000)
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

    /** An administrator does not want to see it again, although its provider still reports it. */
    @Column(nullable = false)
    @ColumnDefault("false")
    private boolean dismissed;

    /** When its provider last reported it, only while nobody has said when it ends. Saving the incidence does not touch it. */
    @Column(name = "last_seen_at", insertable = false, updatable = false)
    private Instant lastSeenAt;

    /** The number of real changes, which the alerts already sent are matched with. */
    @Column(nullable = false)
    @ColumnDefault("0")
    private long revision;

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
                affectedNetwork.map().provider(),
                affectedNetwork.map().externalId(),
                List.copyOf(affectedNetwork.lineExternalIds()),
                occurrence.timestamp(),
                occurrence.timestamp().getZone().getId(),
                occurrence.duration(),
                occurrence.openEnded(),
                description.name(),
                description.summary(),
                classification.severity(),
                classification.cause(),
                occurrence.endsAt(),
                null,
                incidence.isDismissed(),
                null,
                incidence.getRevision(),
                incidence.getVersion()
        );
    }

    public ReportedIncidence toReported() {
        return new ReportedIncidence(toDomain().getIncidenceDetails(), lastSeenAt);
    }

    public Incidence toDomain() {
        return Incidence.reconstitute(
                id,
                version,
                revision,
                dismissed,
                new IncidenceDetails(
                        new AffectedNetwork(new DataSource(mapProvider, mapExternalId), List.copyOf(lineExternalIds)),
                        new Occurrence(timestamp.withZoneSameInstant(ZoneId.of(zoneId)), duration, openEnded),
                        new Description(name, summary),
                        new Classification(severity, cause),
                        externalId
                )
        );
    }

}