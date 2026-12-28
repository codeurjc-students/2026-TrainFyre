package es.codeurjc.students.trainfyre.ingest.domain;

import org.jmolecules.ddd.annotation.ValueObject;

/** Something that a provider says of a trip that is running or about to, by the external id of its timetable. */
@ValueObject
public sealed interface TripReport permits TripPosition, TripForecast, TripCancelled {

    String tripExternalId();
}
