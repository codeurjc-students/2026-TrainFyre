package es.codeurjc.students.trainfyre.ingest.domain;

import org.jmolecules.ddd.annotation.ValueObject;

@ValueObject
public record ReportedLine(String externalId, LineName name, TransportMode mode, LineColors colors) {
}
