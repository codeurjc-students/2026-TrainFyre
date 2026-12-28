package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.statistics.domain.SourceCoverage;
import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

@Entity
@Table(name = "source_coverage")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SourceCoverageEntity {

    @EmbeddedId
    private SourceCoverageEntityId id;

    @Column(name = "hours", nullable = false)
    private List<Integer> hours;

    public SourceCoverageEntity(SourceCoverage coverage) {
        this.id = SourceCoverageEntityId.of(coverage.getId());
        this.hours = List.copyOf(coverage.getHours());
    }

    public SourceCoverage toDomain() {
        return SourceCoverage.reconstitute(id.toDomain(), hours);
    }
}
