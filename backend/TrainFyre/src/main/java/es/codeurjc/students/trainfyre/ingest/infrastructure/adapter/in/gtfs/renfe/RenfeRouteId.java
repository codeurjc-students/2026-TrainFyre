package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.renfe;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * What a Renfe route id says, in its alerts and in its static feed: the nucleus, a sequence number and the line
 * ({@code 10T0017C5}: nucleus 10, line C5). A lowercase letter after the line number is a variant of the same
 * line ({@code C4a} is {@code C4}), so the line is the code a rider knows.
 */
public record RenfeRouteId(String nucleus, String line) {

    private static final Pattern ROUTE = Pattern.compile("^(\\d+)T\\d++(.+)$");
    private static final Pattern LINE_VARIANT = Pattern.compile("^(.*\\d)[a-z]$");

    /** The nucleus and line of the route id, or nothing if it does not follow Renfe's format. */
    public static Optional<RenfeRouteId> parse(String routeId) {
        Matcher route = ROUTE.matcher(routeId == null ? "" : routeId.strip());
        if (!route.matches()) return Optional.empty();

        String routeLine = route.group(2).strip();
        Matcher variant = LINE_VARIANT.matcher(routeLine);

        return Optional.of(new RenfeRouteId(route.group(1), variant.matches() ? variant.group(1) : routeLine));
    }
}
