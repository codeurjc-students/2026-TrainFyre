/**
 * What a data provider reports. The events {@link es.codeurjc.students.trainfyre.ingest.domain.IncidenceReported},
 * {@link es.codeurjc.students.trainfyre.ingest.domain.NetworkMapReported} and
 * {@link es.codeurjc.students.trainfyre.ingest.domain.TimetableReported} and the values they carry are the only thing of this
 * module that the others may use.
 */
@NamedInterface("events")
package es.codeurjc.students.trainfyre.ingest.domain;

import org.springframework.modulith.NamedInterface;
