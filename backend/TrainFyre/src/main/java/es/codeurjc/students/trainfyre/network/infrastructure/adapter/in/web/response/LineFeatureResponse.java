package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.network.domain.Line;
import es.codeurjc.students.trainfyre.network.domain.LineType;

public record LineFeatureResponse(String type, Long id, Properties properties, GeoJsonGeometryResponse geometry) {

    public record Properties(
            Long lineId, String externalId, String shortName, String longName, LineType type, String color, String textColor) {
    }

    public static LineFeatureResponse from(Line line) {
        throw new UnsupportedOperationException();
    }
}
