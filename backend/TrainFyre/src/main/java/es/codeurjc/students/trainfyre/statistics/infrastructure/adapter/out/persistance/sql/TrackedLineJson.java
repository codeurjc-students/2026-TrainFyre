package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.statistics.domain.TrackedLine;

/**
 * A line as it is written in the JSON column of a stored map. The ones written before version 0.2.2 have no code: until
 * the network announces its maps again, which it does at startup, the external id takes its place.
 */
public record TrackedLineJson(Long lineId, String externalId, String code) {

    public static TrackedLineJson from(TrackedLine line) {
        return new TrackedLineJson(line.lineId(), line.externalId(), line.code());
    }

    public TrackedLine toDomain() {
        return new TrackedLine(lineId, externalId, code == null ? externalId : code);
    }
}
