package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.renfe;

import es.codeurjc.students.trainfyre.ingest.domain.LineName;
import es.codeurjc.students.trainfyre.ingest.domain.MapDescription;
import es.codeurjc.students.trainfyre.ingest.domain.NetworkMapReported;
import es.codeurjc.students.trainfyre.ingest.domain.ReportedLine;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsRoute;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticFeed;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticMapMapping;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The Renfe strategy for GTFS static feeds. Its commuter rail zip holds every nucleus of Spain, and a route id is
 * the nucleus, a sequence number and the line ({@code 10T0017C5}: nucleus 10, line C5), the same ids its alerts
 * use, so only the routes of the Madrid nucleus (10) are reported, as one map. Renfe publishes a route for each
 * direction and variant, but a rider knows one line, so the routes are joined by line code ({@code C4a} and
 * {@code C4b} are variants of {@code C4}, as in the alerts), and the line takes the name, mode and colors of its
 * first route. The names come padded with spaces before the dash that joins the stations, which is cleaned.
 * A feed with no Madrid routes reports nothing, so a broken or empty file never replaces the map.
 */
@Component
@Profile("dev")
@PrimaryAdapter
public class RenfeMapMapping implements GtfsStaticMapMapping {

    public static final String PROVIDER = "renfe";
    public static final String MADRID_NUCLEUS = "10";
    public static final String DEFAULT_FEED_URL = "https://ssl.renfe.com/ftransit/Fichero_CER_FOMENTO/fomento_transit.zip";

    private static final Pattern ROUTE = Pattern.compile("^(\\d+)T\\d+(.+)$");
    private static final Pattern LINE_VARIANT = Pattern.compile("^(.*\\d)[a-z]$");
    private static final Pattern PADDED_DASH = Pattern.compile("\\s{2,}-\\s*");
    private static final MapDescription DESCRIPTION = new MapDescription(
            "Renfe Cercanías Madrid", ZoneId.of("Europe/Madrid"), "ES", URI.create("https://www.renfe.com/es/es/cercanias"));

    private final URI feedUri;

    public RenfeMapMapping(@Value("${trainfyre.ingest.renfe.gtfs-url:" + DEFAULT_FEED_URL + "}") String feedUrl) {
        this.feedUri = URI.create(feedUrl);
    }

    @Override
    public String provider() {
        return PROVIDER;
    }

    @Override
    public URI feedUri() {
        return feedUri;
    }

    @Override
    public List<NetworkMapReported> toReports(GtfsStaticFeed feed) {
        Map<String, ReportedLine> linesByCode = new LinkedHashMap<>();
        for (GtfsRoute route : feed.routes()) {
            Matcher id = ROUTE.matcher(route.routeId());
            if (id.matches() && id.group(1).equals(MADRID_NUCLEUS)) {
                String code = lineCodeOf(id.group(2).strip());
                linesByCode.computeIfAbsent(code, ignored -> lineOf(code, route));
            }
        }
        if (linesByCode.isEmpty()) return List.of();

        return List.of(new NetworkMapReported(PROVIDER, MADRID_NUCLEUS, DESCRIPTION, List.copyOf(linesByCode.values())));
    }

    /** A lowercase letter after the line number is a variant of the same line ({@code C4a} is {@code C4}). */
    private static String lineCodeOf(String line) {
        Matcher variant = LINE_VARIANT.matcher(line);

        return variant.matches() ? variant.group(1) : line;
    }

    private static ReportedLine lineOf(String code, GtfsRoute route) {
        ReportedLine standard = route.toLine();
        String longName = route.longName() == null ? null : PADDED_DASH.matcher(route.longName()).replaceAll(" - ");

        return new ReportedLine(code, new LineName(code, longName), standard.mode(), standard.colors());
    }
}
