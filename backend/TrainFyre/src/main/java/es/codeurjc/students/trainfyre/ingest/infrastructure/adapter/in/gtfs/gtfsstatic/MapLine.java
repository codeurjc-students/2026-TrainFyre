package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic;

/** A line of a map, by the external ids with which its provider reports both. */
public record MapLine(String mapExternalId, String lineExternalId) {
}
