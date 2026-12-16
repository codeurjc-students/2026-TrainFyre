package es.codeurjc.students.trainfyre.network.domain.event;

import org.jmolecules.ddd.annotation.ValueObject;

@ValueObject
public record SynchronizedLine(Long lineId, String externalId) {
}
