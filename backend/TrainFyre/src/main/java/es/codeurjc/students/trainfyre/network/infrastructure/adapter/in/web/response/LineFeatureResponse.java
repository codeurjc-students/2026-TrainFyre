package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.network.domain.Line;
import es.codeurjc.students.trainfyre.network.domain.LineType;

/**
 * A line with a geometry as a GeoJSON {@code Feature}: its geometry and, as properties, what a map needs to style
 * and label it. Colors are six hexadecimal digits in uppercase, without {@code #}.
 */
public record LineFeatureResponse(String type, Long id, Properties properties, GeoJsonGeometryResponse geometry) {

    static final String FEATURE = "Feature";

    public record Properties(
            Long lineId, String externalId, String shortName, String longName, LineType type, String color, String textColor) {
    }

    /**
     * @throws IllegalArgumentException if the line has no geometry
     */
    public static LineFeatureResponse from(Line line) {
        if (line.getGeometry() == null) {
            throw new IllegalArgumentException("line " + line.getExternalId() + " has no geometry");
        }

        return new LineFeatureResponse(
                FEATURE,
                line.getId().value(),
                new Properties(
                        line.getId().value(),
                        line.getExternalId(),
                        line.getName().shortName(),
                        line.getName().longName(),
                        line.getType(),
                        line.getColors().color().value(),
                        line.getColors().textColor().value()),
                GeoJsonGeometryResponse.from(line.getGeometry()));
    }
}
