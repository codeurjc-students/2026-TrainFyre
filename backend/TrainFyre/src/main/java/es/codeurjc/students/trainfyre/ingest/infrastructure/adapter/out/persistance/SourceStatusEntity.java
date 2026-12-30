package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.out.persistance;

import es.codeurjc.students.trainfyre.ingest.domain.status.SourceError;
import es.codeurjc.students.trainfyre.ingest.domain.status.SourceStatus;
import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "source_status")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SourceStatusEntity {

    @EmbeddedId
    private SourceStatusEntityId id;

    @Column(name = "last_read_at")
    private Instant lastReadAt;

    @Column(name = "last_error_at")
    private Instant lastErrorAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "last_error")
    private SourceError lastError;

    @Column(name = "valid_until")
    private LocalDate validUntil;

    public SourceStatusEntity(SourceStatus status) {
        this.id = SourceStatusEntityId.of(status.getSource());
        this.lastReadAt = status.getLastReadAt();
        this.lastErrorAt = status.getLastErrorAt();
        this.lastError = status.getLastError();
        this.validUntil = status.getValidUntil();
    }

    public SourceStatus toDomain() {
        return SourceStatus.reconstitute(id.toDomain(), lastReadAt, lastErrorAt, lastError, validUntil);
    }
}
