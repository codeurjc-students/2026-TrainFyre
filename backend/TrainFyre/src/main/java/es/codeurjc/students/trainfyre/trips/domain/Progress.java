package es.codeurjc.students.trainfyre.trips.domain;

import org.jmolecules.ddd.annotation.ValueObject;

/**
 * How far a trip has gone.
 *
 * @param currentCall the position in the trip of the last stop that was recognised, or {@link #UNSEEN}
 * @param lastSighting the last time that its vehicle was seen, or {@code null} if it has not been
 */
@ValueObject
public record Progress(boolean cancelled, int currentCall, Sighting lastSighting) {

    public static final int UNSEEN = -1;
    public static final Progress NONE = new Progress(false, UNSEEN, null);

    Progress withCancelled(boolean isCancelled) {
        return new Progress(isCancelled, currentCall, lastSighting);
    }
}
