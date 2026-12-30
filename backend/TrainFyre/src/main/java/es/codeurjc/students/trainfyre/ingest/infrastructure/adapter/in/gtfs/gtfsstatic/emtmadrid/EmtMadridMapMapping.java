package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.emtmadrid;

import es.codeurjc.students.trainfyre.ingest.domain.LineName;
import es.codeurjc.students.trainfyre.ingest.domain.MapDescription;
import es.codeurjc.students.trainfyre.ingest.domain.NetworkMapReported;
import es.codeurjc.students.trainfyre.ingest.domain.ReportedLine;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsGeometry;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsRoute;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticFeed;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GeometryGtfsStaticMapMapping;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * The EMT Madrid strategy for GTFS static feeds: its public zip holds the whole bus network of Madrid, so it is
 * reported as one map whose lines are the routes, by {@code route_id} ({@code 027}, or {@code 501} for the N1), the same ids its
 * alerts use. Each line also gets its geometry, simplified to five meters, from the shapes of the feed, and the map
 * the smallest rectangle that contains them as bounds. A feed with no routes reports nothing, so a broken or empty file never replaces the map.
 */
@Component
@Profile({"dev", "prod"})
@PrimaryAdapter
public class EmtMadridMapMapping extends GeometryGtfsStaticMapMapping {

    public static final String PROVIDER_ID = "emt-madrid";
    public static final String MAP_EXTERNAL_ID = "madrid";
    public static final String DEFAULT_FEED_URL = "https://servicios.emtmadrid.es:8443/gtfs/transitemt.zip";

    private static final Pattern AFTER_SLASH = Pattern.compile("/\\p{Ll}");
    private static final MapDescription DESCRIPTION = new MapDescription(
            "EMT Madrid", ZoneId.of("Europe/Madrid"), "ES", URI.create("https://www.emtmadrid.es"));

    public EmtMadridMapMapping(@Value("${trainfyre.ingest.emt-madrid.gtfs-url:" + DEFAULT_FEED_URL + "}") String feedUrl) {
        super(PROVIDER_ID, feedUrl);
    }

    @Override
    public List<NetworkMapReported> toReports(GtfsStaticFeed feed) {
        List<ReportedLine> lines = feed.routes().stream().map(route -> lineOf(route, feed)).toList();
        if (lines.isEmpty()) return List.of();

        return List.of(new NetworkMapReported(PROVIDER_ID, MAP_EXTERNAL_ID, DESCRIPTION, GtfsGeometry.boundsOf(lines), lines, feed.stops().stopsOf(lines)));
    }

    private static ReportedLine lineOf(GtfsRoute route, GtfsStaticFeed feed) {
        ReportedLine standard = route.toLine();

        return new ReportedLine(standard.externalId(), nameOf(standard.name()), standard.mode(), standard.colors(),
                GtfsGeometry.of(feed, List.of(route.routeId()), SIMPLIFICATION_TOLERANCE_METERS), feed.stops().of(List.of(route.routeId())));
    }

    /** EMT only writes the first of two places joined by a slash with a capital letter: {@code Puerta del Sol/sevilla}. */
    private static LineName nameOf(LineName name) {
        String longName = AFTER_SLASH.matcher(name.longName()).replaceAll(place -> place.group().toUpperCase(Locale.ROOT));

        return new LineName(name.shortName(), longName);
    }
}
