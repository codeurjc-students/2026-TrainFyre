package es.codeurjc.students.trainfyre.ingest.domain;

import org.jmolecules.ddd.annotation.ValueObject;

@ValueObject
public record LineColors(String color, String textColor) {
}
