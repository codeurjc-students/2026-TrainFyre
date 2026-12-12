package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.network.domain.Line;
import es.codeurjc.students.trainfyre.network.domain.LineType;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/**
 * A line as the API shows it. Colors are six hexadecimal digits in uppercase, without {@code #}.
 */
public record LineResponse(
        Long id,
        String externalId,
        String shortName,
        String longName,
        LineType type,
        String color,
        String textColor,
        boolean hasGeometry
) {

    private static final Comparator<LineResponse> BY_NAME_THEN_EXTERNAL_ID =
            Comparator.comparing(LineResponse::shortName, NaturalOrder.COMPARATOR)
                    .thenComparing(LineResponse::externalId, NaturalOrder.COMPARATOR);

    public static LineResponse from(Line line) {
        return new LineResponse(
                line.getId().value(),
                line.getExternalId(),
                line.getName().shortName(),
                line.getName().longName(),
                line.getType(),
                line.getColors().color().value(),
                line.getColors().textColor().value(),
                line.getGeometry() != null
        );
    }

    /**
     * Converts the lines and sorts them by short name and then external id, in natural order, so the response
     * does not depend on how the lines are stored.
     */
    public static List<LineResponse> fromAll(Collection<Line> lines) {
        return lines.stream().map(LineResponse::from).sorted(BY_NAME_THEN_EXTERNAL_ID).toList();
    }
}
