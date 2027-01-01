package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.metromadrid;

import es.codeurjc.students.trainfyre.ingest.domain.GeoPoint;
import es.codeurjc.students.trainfyre.ingest.domain.LineColors;
import es.codeurjc.students.trainfyre.ingest.domain.LineGeometry;
import es.codeurjc.students.trainfyre.ingest.domain.LineName;
import es.codeurjc.students.trainfyre.ingest.domain.LinePath;
import es.codeurjc.students.trainfyre.ingest.domain.MapBounds;
import es.codeurjc.students.trainfyre.ingest.domain.NetworkMapReported;
import es.codeurjc.students.trainfyre.ingest.domain.ReportedLine;
import es.codeurjc.students.trainfyre.ingest.domain.StopSequence;
import es.codeurjc.students.trainfyre.ingest.domain.TransportMode;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsRoute;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticFeed;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStops;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Profile;

import java.net.URI;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticFixtures.stop;
import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticFixtures.stopsOfALine;
import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticFixtures.stopsOfATrip;
import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticFixtures.stopsOfRoutes;
import static org.assertj.core.api.Assertions.assertThat;

class MetroMadridMapMappingTest {

    private static final GtfsStaticFeed FEED = new GtfsStaticFeed(List.of(
            new GtfsRoute("4__1___", "1", "Pinar de Chamartín-Valdecarros", "1", "2DBEF0", "FFFFFF"),
            new GtfsRoute("4__R___", "R", "Opera-Príncipe Pío", "1", "FFFFFF", "005AA9")));

    private final MetroMadridMapMapping mapping = new MetroMadridMapMapping(MetroMadridMapMapping.DEFAULT_FEED_URL);

    @Test
    void shouldAttributeTheReportsToMetroMadridAndReadTheConsortiumGtfsFromTheMobilityDatabaseCopy() {
        assertThat(mapping.provider()).isEqualTo("metro-madrid");
        assertThat(mapping.feedUri()).isEqualTo(URI.create(
                "https://files.mobilitydatabase.org/mdb-794/mdb-794-202505310235/mdb-794-202505310235.zip"));
    }

    @Test
    void shouldUseTheFeedUrlItIsGiven() {
        assertThat(new MetroMadridMapMapping("http://localhost/metro.zip").feedUri()).isEqualTo(URI.create("http://localhost/metro.zip"));
    }

    @Test
    void shouldReportOneMapOfMadridDescribedAsTheMetroNetwork() {
        NetworkMapReported report = mapping.toReports(FEED).getFirst();

        assertThat(report.provider()).isEqualTo("metro-madrid");
        assertThat(report.externalId()).isEqualTo("madrid");
        assertThat(report.description().name()).isEqualTo("Metro de Madrid");
        assertThat(report.description().timezone()).isEqualTo(ZoneId.of("Europe/Madrid"));
        assertThat(report.description().country()).isEqualTo("ES");
        assertThat(report.description().website()).isEqualTo(URI.create("https://www.metromadrid.es"));
    }

    @Test
    void shouldReportOnlyOneMapWithAllTheRoutesAsMetroLinesByTheirLineCode() {
        List<NetworkMapReported> reports = mapping.toReports(FEED);

        assertThat(reports).hasSize(1);
        assertThat(reports.getFirst().lines()).containsExactly(
                new ReportedLine("L1", new LineName("L1", "Pinar de Chamartín-Valdecarros"), TransportMode.METRO, new LineColors("2DBEF0", "FFFFFF")),
                new ReportedLine("R", new LineName("R", "Opera-Príncipe Pío"), TransportMode.METRO, new LineColors("FFFFFF", "005AA9")));
    }

    @Test
    void shouldReportNothingWhenTheFeedHasNoRoutesSoAnEmptyOrBrokenFeedNeverReplacesTheMap() {
        assertThat(mapping.toReports(new GtfsStaticFeed(List.of()))).isEmpty();
    }

    @Test
    void shouldExistOnlyInTheDevAndProdProfilesAsAPrimaryAdapter() {
        Profile profile = MetroMadridMapMapping.class.getAnnotation(Profile.class);

        assertThat(profile).isNotNull();
        assertThat(profile.value()).containsExactlyInAnyOrder("dev", "prod");
        assertThat(MetroMadridMapMapping.class).hasAnnotation(PrimaryAdapter.class);
    }

    @Test
    void shouldPrefixLToNumericShortNamesKeepTheOtherOnesAndFallBackToTheRouteIdWithNoShortName() {
        List<ReportedLine> lines = mapping.toReports(new GtfsStaticFeed(List.of(
                new GtfsRoute("4__12___", "12", "MetroSur", "1", "A49800", "FFFFFF"),
                new GtfsRoute("4__ML1__", "ML1", "Pinar de Chamartín-Las Tablas", "0", "0178BC", "FFFFFF"),
                new GtfsRoute("4__X___", null, "Special", "1", null, null)))).getFirst().lines();

        assertThat(lines).extracting(ReportedLine::externalId).containsExactly("L12", "ML1", "4__X___");
    }

    @Test
    void shouldReportOneLineWhenTwoRoutesShareTheSameLineCode() {
        List<ReportedLine> lines = mapping.toReports(new GtfsStaticFeed(List.of(
                new GtfsRoute("4__1_a_", "1", "Pinar de Chamartín-Valdecarros", "1", "2DBEF0", "FFFFFF"),
                new GtfsRoute("4__1_b_", "1", "Valdecarros-Pinar de Chamartín", "1", "2DBEF0", "FFFFFF")))).getFirst().lines();

        assertThat(lines).extracting(ReportedLine::externalId).containsExactly("L1");
    }

    private static final GeoPoint SOUTH_WEST = new GeoPoint(40.000, -3.100);
    private static final GeoPoint MIDDLE = new GeoPoint(40.001, -3.100);
    private static final GeoPoint NORTH = new GeoPoint(40.002, -3.100);
    private static final GeoPoint EAST = new GeoPoint(40.001, -3.000);
    private static final GtfsRoute L1 = new GtfsRoute("4__1___", "1", "One", "1", "2DBEF0", "FFFFFF");
    private static final GtfsRoute L2 = new GtfsRoute("4__2___", "2", "Two", "1", "ED1C24", "FFFFFF");

    private static LineGeometry geometryOf(GeoPoint... points) {
        return new LineGeometry(List.of(new LinePath(List.of(points))));
    }

    private static GtfsStaticFeed feedWith(Map<String, LineGeometry> geometries) {
        return new GtfsStaticFeed(List.of(L1, L2), geometries);
    }

    @Test
    void shouldAskForTheGeometryOfTheFeedBecauseTheConsortiumPublishesTheShapesOfItsLines() {
        assertThat(mapping.readsGeometry()).isTrue();
    }

    @Test
    void shouldReportTheGeometryOfEachLineSimplifiedAndNoneForTheLinesWithoutShapes() {
        List<ReportedLine> lines = mapping.toReports(feedWith(Map.of("4__1___", geometryOf(SOUTH_WEST, MIDDLE, NORTH)))).getFirst().lines();

        assertThat(lines.getFirst().geometry()).isEqualTo(geometryOf(SOUTH_WEST, NORTH));
        assertThat(lines.getLast().geometry()).isNull();
    }

    @Test
    void shouldKeepTheCornersOfTheGeometryWhenSimplifying() {
        List<ReportedLine> lines = mapping.toReports(feedWith(Map.of("4__1___", geometryOf(SOUTH_WEST, EAST, NORTH)))).getFirst().lines();

        assertThat(lines.getFirst().geometry()).isEqualTo(geometryOf(SOUTH_WEST, EAST, NORTH));
    }

    @Test
    void shouldReportTheBoundsAsTheSmallestRectangleThatContainsEveryLineGeometry() {
        NetworkMapReported report = mapping.toReports(feedWith(Map.of(
                "4__1___", geometryOf(SOUTH_WEST, NORTH),
                "4__2___", geometryOf(new GeoPoint(40.0005, -3.2), EAST)))).getFirst();

        assertThat(report.bounds()).isEqualTo(new MapBounds(new GeoPoint(40.000, -3.200), new GeoPoint(40.002, -3.000)));
    }

    @Test
    void shouldReportNoBoundsWhenNoLineHasGeometry() {
        assertThat(mapping.toReports(feedWith(Map.of())).getFirst().bounds()).isNull();
    }

    @Test
    void shouldReportTheStopsOfEachLineAndTheOnesOfTheMap() {
        NetworkMapReported report = mapping.toReports(new GtfsStaticFeed(List.of(L1, L2), Map.of(), stopsOfRoutes("4__1___"))).getFirst();

        assertThat(report.stops()).containsExactly(stop("A"), stop("B"));
        assertThat(report.lines().getFirst().stops()).isEqualTo(stopsOfALine());
        assertThat(report.lines().getLast().stops()).isNull();
    }

    @Test
    void shouldReportTheNamesOfTheStopsAndOfTheDestinationsWellWritten() {
        GtfsStops stops = stopsOfATrip("4__1___", "PRINCIPE PIO", stop("A", "GRAN VIA"), stop("B", "PRINCIPE PIO"));

        NetworkMapReported report = mapping.toReports(new GtfsStaticFeed(List.of(L1), Map.of(), stops)).getFirst();

        assertThat(report.stops()).containsExactly(stop("A", "Gran Vía"), stop("B", "Príncipe Pío"));
        assertThat(report.lines().getFirst().stops().sequences())
                .containsExactly(new StopSequence("Príncipe Pío", List.of("A", "B")));
    }
}
