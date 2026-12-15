package es.codeurjc.students.trainfyre.common;

import org.jmolecules.ddd.annotation.ValueObject;

/**
 * What an upsert did: {@code CREATED} when there was nothing to update, {@code UPDATED} when the stored data
 * differed from the reported one, and {@code UNCHANGED} when it was the same and nothing was written.
 */
@ValueObject
public enum UpsertResult {
    CREATED, UPDATED, UNCHANGED
}
