package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql;

/**
 * Tells a whole map from a line in the key of a stored statistic, because a line id of 0 is a valid line.
 */
enum StatisticTargetType {
    MAP,
    LINE
}
