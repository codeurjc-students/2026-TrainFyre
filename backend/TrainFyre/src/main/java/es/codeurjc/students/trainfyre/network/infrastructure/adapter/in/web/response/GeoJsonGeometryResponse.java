package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.network.domain.LineGeometry;

import java.util.List;

public record GeoJsonGeometryResponse(String type, List<List<List<Double>>> coordinates) {

    public static GeoJsonGeometryResponse from(LineGeometry geometry) {
        throw new UnsupportedOperationException();
    }
}
