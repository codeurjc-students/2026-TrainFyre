package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.network.domain.Line;
import es.codeurjc.students.trainfyre.network.domain.LineType;

import java.util.Collection;
import java.util.List;

public record LineResponse(
        Long id,
        String externalId,
        String shortName,
        String longName,
        LineType type,
        String color,
        String textColor
) {

    public static LineResponse from(Line line) {
        throw new UnsupportedOperationException();
    }

    public static List<LineResponse> fromAll(Collection<Line> lines) {
        throw new UnsupportedOperationException();
    }
}
