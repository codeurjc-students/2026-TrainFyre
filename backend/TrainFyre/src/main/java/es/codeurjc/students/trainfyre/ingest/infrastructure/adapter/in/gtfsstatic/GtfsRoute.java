package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfsstatic;

import es.codeurjc.students.trainfyre.ingest.domain.ReportedLine;

public record GtfsRoute(String routeId, String shortName, String longName, String routeType, String color, String textColor) {

    public ReportedLine toLine() {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
