package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.network.application.port.in.command.UpdateLineCommand;
import es.codeurjc.students.trainfyre.network.application.port.in.ref.LineRef;
import es.codeurjc.students.trainfyre.network.application.port.in.ref.MapRef;
import es.codeurjc.students.trainfyre.network.domain.GeoPoint;
import es.codeurjc.students.trainfyre.network.domain.LineChanges;
import es.codeurjc.students.trainfyre.network.domain.LineGeometry;
import es.codeurjc.students.trainfyre.network.domain.LinePath;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;

/**
 * The geometry of a line as a GeoJSON geometry: a {@code MultiLineString}, or a {@code LineString}, which is read as
 * a geometry with a single path. Points are {@code [longitude, latitude]} pairs, as GeoJSON writes them, and an
 * altitude after them is ignored. This and its response counterpart are the only places of the web adapter that swap
 * the order to the latitude first of the domain. The coordinates are read as plain lists, so their shape is checked
 * here and what the numbers mean is left to the domain. The total number of points is limited.
 */
public record LineGeometryRequest(
        @NotBlank String type,
        @NotNull List<?> coordinates
) {

    private static final String LINE_STRING = "LineString";
    private static final String MULTI_LINE_STRING = "MultiLineString";
    private static final int LONGITUDE = 0;
    private static final int LATITUDE = 1;
    private static final int MIN_VALUES = 2;

    /**
     * @throws IllegalArgumentException if the type is not supported, the coordinates do not have the shape of the
     *         type, there are more points than the limit, or the domain rejects them
     */
    public LineGeometry toDomain() {
        List<?> paths = switch (type) {
            case LINE_STRING -> List.of(coordinates);
            case MULTI_LINE_STRING -> coordinates;
            default -> throw new IllegalArgumentException("type should be LineString or MultiLineString");
        };

        List<LinePath> linePaths = paths.stream().map(LineGeometryRequest::pathOf).toList();
        int points = linePaths.stream().mapToInt(path -> path.points().size()).sum();
        if (points > NetworkConstraints.MAX_GEOMETRY_POINTS) {
            throw new IllegalArgumentException("a geometry can have at most " + NetworkConstraints.MAX_GEOMETRY_POINTS + " points");
        }

        return new LineGeometry(linePaths);
    }

    /**
     * @throws IllegalArgumentException if the geometry is not valid
     */
    public UpdateLineCommand toCommand(MapRef map, LineRef line, Instant now) {
        return new UpdateLineCommand(map, line, new LineChanges(null, null, null, toDomain()), now);
    }

    private static LinePath pathOf(Object path) {
        List<GeoPoint> points = asList(path, "a path should be a list of points").stream().map(LineGeometryRequest::pointOf).toList();

        return new LinePath(points);
    }

    private static GeoPoint pointOf(Object point) {
        List<?> values = asList(point, "a point should be a list of numbers");
        if (values.size() < MIN_VALUES) {
            throw new IllegalArgumentException("a point should have a longitude and a latitude");
        }

        return new GeoPoint(number(values.get(LATITUDE)), number(values.get(LONGITUDE)));
    }

    private static List<?> asList(Object value, String message) {
        if (value instanceof List<?> list) {
            return list;
        }
        throw new IllegalArgumentException(message);
    }

    private static double number(Object value) {
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        throw new IllegalArgumentException("the coordinates should be numbers");
    }
}
