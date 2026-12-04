package es.codeurjc.students.trainfyre.ingest.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.net.URI;
import java.time.ZoneId;

@ValueObject
public record MapDescription(String name, ZoneId timezone, String country, URI website) {
}
