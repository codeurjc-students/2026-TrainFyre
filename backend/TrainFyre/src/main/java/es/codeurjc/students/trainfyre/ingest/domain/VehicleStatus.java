package es.codeurjc.students.trainfyre.ingest.domain;

import org.jmolecules.ddd.annotation.ValueObject;

/** What a vehicle is doing with respect to a stop: arriving at it, stopped at it, just gone from it or on its way to it. */
@ValueObject
public enum VehicleStatus {
    ARRIVING, STOPPED, DEPARTED, IN_TRANSIT
}
