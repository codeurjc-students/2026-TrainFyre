package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.network.domain.LineColors;

public record LineColorsRequest(String color, String textColor) {

    public LineColors toDomain() {
        throw new UnsupportedOperationException();
    }
}
