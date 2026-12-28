package es.codeurjc.students.trainfyre.ingest.domain;

import org.jmolecules.ddd.annotation.ValueObject;

/** What a source tells: the incidences of a provider, or where its trips are. */
@ValueObject
public enum SourceKind {
    INCIDENCES, TRIPS
}
