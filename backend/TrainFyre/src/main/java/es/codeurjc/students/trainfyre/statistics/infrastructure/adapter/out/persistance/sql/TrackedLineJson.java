package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql;

/**
 * A line as it is written in the JSON column of a stored map.
 */
public record TrackedLineJson(Long lineId, String externalId) {
}
