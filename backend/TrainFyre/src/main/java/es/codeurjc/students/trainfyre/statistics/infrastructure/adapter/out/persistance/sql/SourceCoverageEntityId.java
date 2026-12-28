package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.statistics.domain.SourceCoverageId;
import es.codeurjc.students.trainfyre.statistics.domain.SourceKind;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDate;

/** The composite primary key of the hours of a source. */
@Embeddable
@Getter
@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class SourceCoverageEntityId implements Serializable {

    @Column(name = "provider", nullable = false)
    private String provider;

    @Enumerated(EnumType.STRING)
    @Column(name = "kind", nullable = false)
    private SourceKind kind;

    @Column(name = "read_date", nullable = false)
    private LocalDate readDate;

    public static SourceCoverageEntityId of(SourceCoverageId id) {
        return new SourceCoverageEntityId(id.provider(), id.kind(), id.date());
    }

    public SourceCoverageId toDomain() {
        return new SourceCoverageId(provider, kind, readDate);
    }
}
