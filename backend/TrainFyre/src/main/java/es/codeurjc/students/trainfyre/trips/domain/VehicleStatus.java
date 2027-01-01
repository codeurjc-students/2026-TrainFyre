package es.codeurjc.students.trainfyre.trips.domain;

import org.jmolecules.ddd.annotation.ValueObject;

/** What a vehicle does with the stop that its provider names. */
@ValueObject
public enum VehicleStatus {
    ARRIVING, STOPPED, DEPARTED, IN_TRANSIT
}
