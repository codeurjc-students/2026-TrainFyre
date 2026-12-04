package es.codeurjc.students.trainfyre.common;

import org.jmolecules.ddd.annotation.ValueObject;

@ValueObject
public enum UpsertResult {
    CREATED, UPDATED, UNCHANGED
}
