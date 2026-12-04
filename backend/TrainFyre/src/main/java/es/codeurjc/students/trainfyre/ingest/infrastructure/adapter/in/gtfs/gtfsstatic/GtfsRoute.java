package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic;

import es.codeurjc.students.trainfyre.ingest.domain.LineColors;
import es.codeurjc.students.trainfyre.ingest.domain.LineName;
import es.codeurjc.students.trainfyre.ingest.domain.ReportedLine;
import es.codeurjc.students.trainfyre.ingest.domain.TransportMode;

/**
 * A row of the {@code routes.txt} of a GTFS static feed, with the values as written (any of them but the id may
 * be {@code null}). It is the standard way to read a line, so the strategies of the providers that follow the
 * standard only have to say which routes make up a map.
 * <ul>
 *   <li>The external id of the line is the {@code route_id}.</li>
 *   <li>A route with only one name uses it for both; one with none uses its id.</li>
 *   <li>The {@code route_type} is read with its basic values and the extended ones of Google (a hundred for
 *   each family: 1xx rail, 2xx coach, 4xx metro, 7xx bus, 9xx tram, 10xx water); anything else, or unreadable,
 *   is {@code OTHER}.</li>
 *   <li>The colors are the ones of the route if its {@code route_color} is valid; a text color that is missing
 *   or invalid is black, as the standard says. With no valid color the line has none, and it gets a default.</li>
 * </ul>
 */
public record GtfsRoute(String routeId, String shortName, String longName, String routeType, String color, String textColor) {

    private static final String DEFAULT_TEXT_COLOR = "000000";

    public ReportedLine toLine() {
        return new ReportedLine(routeId, nameOf(), modeOf(routeType), colorsOf());
    }

    private LineName nameOf() {
        boolean hasName = !isBlank(shortName) || !isBlank(longName);

        return hasName ? new LineName(shortName, longName) : new LineName(routeId, routeId);
    }

    private LineColors colorsOf() {
        if (isBlank(color)) return null;

        try {
            return new LineColors(color, validTextColor());
        } catch (IllegalArgumentException invalidColor) {
            return null;
        }
    }

    private String validTextColor() {
        if (isBlank(textColor)) return DEFAULT_TEXT_COLOR;

        try {
            return new LineColors(textColor, textColor).color();
        } catch (IllegalArgumentException invalidTextColor) {
            return DEFAULT_TEXT_COLOR;
        }
    }

    private static TransportMode modeOf(String routeType) {
        int type;
        try {
            type = Integer.parseInt(routeType == null ? "" : routeType.strip());
        } catch (NumberFormatException unreadable) {
            return TransportMode.OTHER;
        }

        return switch (type) {
            case 0 -> TransportMode.TRAM;
            case 1 -> TransportMode.METRO;
            case 2 -> TransportMode.RAIL;
            case 3 -> TransportMode.BUS;
            case 4 -> TransportMode.FERRY;
            default -> extendedModeOf(type);
        };
    }

    private static TransportMode extendedModeOf(int type) {
        return switch (type / 100) {
            case 1 -> TransportMode.RAIL;
            case 2, 7 -> TransportMode.BUS;
            case 4 -> TransportMode.METRO;
            case 9 -> TransportMode.TRAM;
            case 10 -> TransportMode.FERRY;
            default -> TransportMode.OTHER;
        };
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
