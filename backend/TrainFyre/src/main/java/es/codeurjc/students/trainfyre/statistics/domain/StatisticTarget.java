package es.codeurjc.students.trainfyre.statistics.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.util.UUID;

@ValueObject
sealed interface StatisticTarget permits MapTarget, LineTarget {}
record MapTarget(UUID mapId) implements StatisticTarget {}
record LineTarget(UUID mapId, Long lineId) implements StatisticTarget {}
