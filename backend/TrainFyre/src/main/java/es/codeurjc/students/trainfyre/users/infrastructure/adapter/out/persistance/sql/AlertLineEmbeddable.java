package es.codeurjc.students.trainfyre.users.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.users.domain.AlertLine;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AlertLineEmbeddable {

    @Column(name = "line_id", nullable = false)
    private Long lineId;

    @Column(name = "external_id", nullable = false)
    private String externalId;

    @Column(name = "code", nullable = false)
    private String code;

    AlertLineEmbeddable(AlertLine line) {
        this.lineId = line.lineId();
        this.externalId = line.externalId();
        this.code = line.code();
    }

    AlertLine toDomain() {
        return new AlertLine(lineId, externalId, code);
    }
}
