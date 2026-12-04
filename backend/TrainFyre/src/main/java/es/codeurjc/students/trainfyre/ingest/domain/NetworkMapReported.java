package es.codeurjc.students.trainfyre.ingest.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.util.List;

@ValueObject
public record NetworkMapReported(String provider, String externalId, MapDescription description, List<ReportedLine> lines) {
}
