package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.network.domain.MapBounds;

public record MapBoundsResponse(double south, double west, double north, double east) {

    public static MapBoundsResponse from(MapBounds bounds) {
        throw new UnsupportedOperationException();
    }
}
