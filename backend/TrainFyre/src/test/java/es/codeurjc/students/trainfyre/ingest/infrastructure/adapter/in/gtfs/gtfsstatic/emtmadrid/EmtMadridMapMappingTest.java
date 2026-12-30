package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.emtmadrid;

import es.codeurjc.students.trainfyre.ingest.domain.GeoPoint;
import es.codeurjc.students.trainfyre.ingest.domain.LineColors;
import es.codeurjc.students.trainfyre.ingest.domain.LineGeometry;
import es.codeurjc.students.trainfyre.ingest.domain.LineName;
import es.codeurjc.students.trainfyre.ingest.domain.LinePath;
import es.codeurjc.students.trainfyre.ingest.domain.MapBounds;
import es.codeurjc.students.trainfyre.ingest.domain.NetworkMapReported;
import es.codeurjc.students.trainfyre.ingest.domain.ReportedLine;
import es.codeurjc.students.trainfyre.ingest.domain.TransportMode;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsRoute;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticFeed;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.emtmadrid.EmtMadridMapMapping;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Profile;

import java.net.URI;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticFixtures.stop;
import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticFixtures.stopsOfALine;
import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticFixtures.stopsOfRoutes;
import static org.assertj.core.api.Assertions.assertThat;

class EmtMadridMapMappingTest {

    private static final GtfsStaticFeed FEED = new GtfsStaticFeed(List.of(
            new GtfsRoute("001", "1", "Plaza de Cristo Rey - Prosperidad", "3", "0178BC", "FFFFFF"),
            new GtfsRoute("N1", "N1", "Plaza de Cibeles - Hortaleza", "3", "0178BC", "FFFFFF")));

    private final EmtMadridMapMapping mapping = new EmtMadridMapMapping(EmtMadridMapMapping.DEFAULT_FEED_URL);

    @Test
    void shouldAttributeTheReportsToEmtMadridAndReadItsPublicZip() {
        assertThat(mapping.provider()).isEqualTo("emt-madrid");
        assertThat(mapping.feedUri()).isEqualTo(URI.create("https://servicios.emtmadrid.es:8443/gtfs/transitemt.zip"));
    }

    @Test
    void shouldUseTheFeedUrlItIsGiven() {
        assertThat(new EmtMadridMapMapping("http://localhost/emt.zip").feedUri()).isEqualTo(URI.create("http://localhost/emt.zip"));
    }

    @Test
    void shouldReportOneMapOfMadridDescribedAsTheEmtBusNetwork() {
        NetworkMapReported report = mapping.toReports(FEED).getFirst();

        assertThat(report.provider()).isEqualTo("emt-madrid");
        assertThat(report.externalId()).isEqualTo("madrid");
        assertThat(report.description().name()).isEqualTo("EMT Madrid");
        assertThat(report.description().timezone()).isEqualTo(ZoneId.of("Europe/Madrid"));
        assertThat(report.description().country()).isEqualTo("ES");
        assertThat(report.description().website()).isEqualTo(URI.create("https://www.emtmadrid.es"));
    }

    @Test
    void shouldReportOnlyOneMapWithAllTheRoutesAsLinesByRouteId() {
        List<NetworkMapReported> reports = mapping.toReports(FEED);

        assertThat(reports).hasSize(1);
        assertThat(reports.getFirst().lines()).containsExactly(
                new ReportedLine("001", new LineName("1", "Plaza de Cristo Rey - Prosperidad"), TransportMode.BUS, new LineColors("0178BC", "FFFFFF")),
                new ReportedLine("N1", new LineName("N1", "Plaza de Cibeles - Hortaleza"), TransportMode.BUS, new LineColors("0178BC", "FFFFFF")));
    }

    @Test
    void shouldStartWithACapitalLetterTheSecondOfTwoPlacesJoinedByASlash() {
        GtfsStaticFeed feed = new GtfsStaticFeed(List.of(
                new GtfsRoute("005", "5", "Puerta del Sol/sevilla - Estacion de Chamartin", "3", "0178BC", "FFFFFF")));

        assertThat(mapping.toReports(feed).getFirst().lines().getFirst().name())
                .isEqualTo(new LineName("5", "Puerta del Sol/Sevilla - Estacion de Chamartin"));
    }

    @Test
    void shouldReportNothingWhenTheFeedHasNoRoutesSoAnEmptyOrBrokenFeedNeverReplacesTheMap() {
        assertThat(mapping.toReports(new GtfsStaticFeed(List.of()))).isEmpty();
    }

    @Test
    void shouldExistOnlyInTheDevAndProdProfilesAsAPrimaryAdapter() {
        Profile profile = EmtMadridMapMapping.class.getAnnotation(Profile.class);

        assertThat(profile).isNotNull();
        assertThat(profile.value()).containsExactlyInAnyOrder("dev", "prod");
        assertThat(EmtMadridMapMapping.class).hasAnnotation(org.jmolecules.architecture.hexagonal.PrimaryAdapter.class);
    }

    private static final GeoPoint SOUTH_WEST = new GeoPoint(40.000, -3.100);
    private static final GeoPoint MIDDLE = new GeoPoint(40.001, -3.100);
    private static final GeoPoint NORTH = new GeoPoint(40.002, -3.100);
    private static final GeoPoint EAST = new GeoPoint(40.001, -3.000);

    private static LineGeometry geometryOf(GeoPoint... points) {
        return new LineGeometry(List.of(new LinePath(List.of(points))));
    }

    private static GtfsStaticFeed feedWith(Map<String, LineGeometry> geometries) {
        return new GtfsStaticFeed(FEED.routes(), geometries);
    }

    @Test
    void shouldAskForTheGeometryOfTheFeedBecauseEmtPublishesTheShapesOfItsLines() {
        assertThat(mapping.readsGeometry()).isTrue();
    }

    @Test
    void shouldReportTheGeometryOfEachLineSimplifiedAndNoneForTheLinesWithoutShapes() {
        List<ReportedLine> lines = mapping.toReports(feedWith(Map.of("001", geometryOf(SOUTH_WEST, MIDDLE, NORTH)))).getFirst().lines();

        assertThat(lines.getFirst().geometry()).isEqualTo(geometryOf(SOUTH_WEST, NORTH));
        assertThat(lines.getLast().geometry()).isNull();
    }

    @Test
    void shouldReportTheBoundsAsTheSmallestRectangleThatContainsEveryLineGeometryAndNoneWithoutShapes() {
        NetworkMapReported withShapes = mapping.toReports(feedWith(Map.of(
                "001", geometryOf(SOUTH_WEST, NORTH), "N1", geometryOf(new GeoPoint(40.0005, -3.2), EAST)))).getFirst();

        assertThat(withShapes.bounds()).isEqualTo(new MapBounds(new GeoPoint(40.000, -3.200), new GeoPoint(40.002, -3.000)));
        assertThat(mapping.toReports(feedWith(Map.of())).getFirst().bounds()).isNull();
    }

    @Test
    void shouldReportTheStopsOfEachLineAndTheOnesOfTheMap() {
        NetworkMapReported report = mapping.toReports(new GtfsStaticFeed(FEED.routes(), Map.of(), stopsOfRoutes("001"))).getFirst();

        assertThat(report.stops()).containsExactly(stop("A"), stop("B"));
        assertThat(report.lines().getFirst().stops()).isEqualTo(stopsOfALine());
        assertThat(report.lines().getLast().stops()).isNull();
    }
}
