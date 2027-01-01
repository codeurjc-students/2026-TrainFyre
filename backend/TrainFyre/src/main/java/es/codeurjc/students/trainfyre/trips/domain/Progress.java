package es.codeurjc.students.trainfyre.trips.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.Instant;

/**
 * How far a trip has gone.
 *
 * @param left whether its vehicle has been seen going from one stop to another
 * @param currentCall the position in the trip of the last stop that was recognised, or {@code null} if none has been
 * @param lastSighting the last time that its vehicle was seen, or {@code null} if it has not been
 * @param stillSince the first of the last sightings in which it has not moved, or {@code null} if it has not been seen
 */
@ValueObject
public record Progress(boolean cancelled, boolean left, Integer currentCall, Sighting lastSighting, Instant stillSince) {

    public static final Progress NONE = new Progress(false, false, null, null, null);

    /** The position where the rest of the trip begins: the first one if no stop has been recognised. */
    int restOfTheTrip() {
        return currentCall == null ? 0 : currentCall;
    }

    Progress withCancelled(boolean isCancelled) {
        return new Progress(isCancelled, left, currentCall, lastSighting, stillSince);
    }
}
