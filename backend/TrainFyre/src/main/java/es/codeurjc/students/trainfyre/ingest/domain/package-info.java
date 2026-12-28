/**
 * What a data provider reports. The events {@link es.codeurjc.students.trainfyre.ingest.domain.IncidenceReported},
 * {@link es.codeurjc.students.trainfyre.ingest.domain.NetworkMapReported},
 * {@link es.codeurjc.students.trainfyre.ingest.domain.TimetableReported},
 * {@link es.codeurjc.students.trainfyre.ingest.domain.TripsReported} and
 * {@link es.codeurjc.students.trainfyre.ingest.domain.SourceRead} and the values they carry are the only thing of this
 * module that the others may use.
 */
@NamedInterface("events")
package es.codeurjc.students.trainfyre.ingest.domain;

import org.springframework.modulith.NamedInterface;
