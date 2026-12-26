package es.codeurjc.students.trainfyre.statistics.application.port.in.query;

import org.jmolecules.architecture.cqrs.QueryModel;

import java.util.UUID;

/**
 * Asks for the days that a map has statistics of.
 *
 * @param mapId the id that the network module gave the map
 * @throws NullPointerException if the map id is {@code null}
 */
@QueryModel
public record GetStatisticRangeQuery(UUID mapId) { }
