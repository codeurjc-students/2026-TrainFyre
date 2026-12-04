package es.codeurjc.students.trainfyre.network.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.util.List;

@ValueObject
public record LinePath(List<Coordinate> points) {
}
