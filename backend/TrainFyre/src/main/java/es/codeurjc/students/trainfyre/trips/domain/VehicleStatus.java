package es.codeurjc.students.trainfyre.trips.domain;

import org.jmolecules.ddd.annotation.ValueObject;

/** What a vehicle does with the stop that its provider names: it has left it if it is {@code DEPARTED}, and goes to it if it is in transit. */
@ValueObject
public enum VehicleStatus {
    ARRIVING, STOPPED, DEPARTED, IN_TRANSIT
}
