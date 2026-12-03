package es.codeurjc.students.trainfyre.ingest.domain;

public record IncidenceReported(String provider, String externalId, AffectedNetwork affectedNetwork, Occurrence occurrence, Description description, Classification classification) { }
