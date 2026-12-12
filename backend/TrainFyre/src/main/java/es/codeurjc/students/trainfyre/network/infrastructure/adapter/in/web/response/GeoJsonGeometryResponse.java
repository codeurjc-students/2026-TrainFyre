package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.network.domain.GeoPoint;
import es.codeurjc.students.trainfyre.network.domain.LineGeometry;

import java.util.List;

/**
 * A GeoJSON {@code MultiLineString}: a list of paths, each a list of {@code [longitude, latitude]} pairs. GeoJSON
 * writes the longitude first, the opposite of the domain, and this and its request counterpart are the only places
 * of the web adapter that swap them.
 */
public record GeoJsonGeometryResponse(String type, List<List<List<Double>>> coordinates) {

    static final String MULTI_LINE_STRING = "MultiLineString";

    public static GeoJsonGeometryResponse from(LineGeometry geometry) {
        List<List<List<Double>>> coordinates = geometry.paths().stream()
                .map(path -> path.points().stream().map(GeoJsonGeometryResponse::pairOf).toList())
                .toList();

        return new GeoJsonGeometryResponse(MULTI_LINE_STRING, coordinates);
    }

    private static List<Double> pairOf(GeoPoint point) {
        return List.of(point.longitude(), point.latitude());
    }
}
