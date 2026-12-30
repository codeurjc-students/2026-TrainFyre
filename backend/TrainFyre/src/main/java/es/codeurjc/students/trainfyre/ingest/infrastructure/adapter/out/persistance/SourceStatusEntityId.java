package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.out.persistance;

import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedKind;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedSource;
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

/** The composite primary key of the status of a source. */
@Embeddable
@Getter
@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class SourceStatusEntityId implements Serializable {

    @Column(name = "provider", nullable = false)
    private String provider;

    @Enumerated(EnumType.STRING)
    @Column(name = "kind", nullable = false)
    private FeedKind kind;

    public static SourceStatusEntityId of(FeedSource source) {
        return new SourceStatusEntityId(source.provider(), source.kind());
    }

    public FeedSource toDomain() {
        return new FeedSource(provider, kind);
    }
}
