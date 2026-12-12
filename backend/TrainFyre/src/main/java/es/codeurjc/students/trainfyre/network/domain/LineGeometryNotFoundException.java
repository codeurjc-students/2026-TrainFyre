package es.codeurjc.students.trainfyre.network.domain;

/**
 * Thrown when the geometry of a {@link Line} is requested and the line has none.
 */
public class LineGeometryNotFoundException extends RuntimeException {

    public LineGeometryNotFoundException(String message) {
        super(message);
    }
}
