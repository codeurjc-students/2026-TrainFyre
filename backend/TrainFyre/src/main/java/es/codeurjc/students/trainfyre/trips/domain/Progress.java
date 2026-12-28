package es.codeurjc.students.trainfyre.trips.domain;

import org.jmolecules.ddd.annotation.ValueObject;

/**
 * How far a trip has gone.
 *
 * @param left whether its vehicle has been seen going from one stop to another
 * @param currentCall the position in the trip of the last stop that was recognised, or {@link #UNSEEN}
 * @param lastSighting the last time that its vehicle was seen, or {@code null} if it has not been
 */
@ValueObject
public record Progress(boolean cancelled, boolean left, int currentCall, Sighting lastSighting) {

    public static final int UNSEEN = -1;
    public static final Progress NONE = new Progress(false, false, UNSEEN, null);

    Progress withCancelled(boolean isCancelled) {
        return new Progress(isCancelled, left, currentCall, lastSighting);
    }
}
