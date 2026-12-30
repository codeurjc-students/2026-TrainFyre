package es.codeurjc.students.trainfyre.ingest.domain.status;

import org.jmolecules.ddd.annotation.ValueObject;

/** Why the reading of a source was not good. */
@ValueObject
public enum SourceError {

    /** The provider did not answer, or answered with an error. */
    UNREACHABLE,

    /** What it sent is not what this source should have. */
    INVALID,

    /** It sent a timetable without all its files, or with days that have almost no trips. */
    INCOMPLETE
}
