package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.renfe;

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
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Profile;

import java.net.URI;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class RenfeMapMappingTest {

    private static final String PADDED_C1 = "Principe Pio                            -Aeropuerto-T4";
    private static final GtfsRoute C1 = new GtfsRoute("10T0001C1", "C1", PADDED_C1, "2", "75B6E0", "FFFFFF");
    private static final GtfsRoute C1_BACK = new GtfsRoute("10T0002C1", "C1", "Aeropuerto-T4                           -Principe Pio", "2", "75B6E0", "FFFFFF");
    private static final GtfsRoute C4 = new GtfsRoute("10T0011C4", "C4", "Chamartín - Clara Campoamor             -Parla", "2", "2C2A86", "FFFFFF");
    private static final GtfsRoute C4A = new GtfsRoute("10T0013C4a", "C4a", "Alcobendas-S.Sebast. de los Reyes       -Parla", "2", "2C2A86", "FFFFFF");
    private static final GtfsRoute C4B = new GtfsRoute("10T0015C4b", "C4b", "Colmenar Viejo                          -Parla", "2", "2C2A86", "FFFFFF");
    private static final GtfsRoute BARCELONA_R1 = new GtfsRoute("51T0001R1", "R1", "Molins de Rei-L'Hospitalet", "2", "70B3E0", "FFFFFF");

    private final RenfeMapMapping mapping = new RenfeMapMapping(RenfeMapMapping.DEFAULT_FEED_URL);

    private static GtfsStaticFeed feedOf(GtfsRoute... routes) {
        return new GtfsStaticFeed(List.of(routes));
    }

    @Test
    void shouldAttributeTheReportsToRenfeAndReadItsCommuterRailZip() {
        assertThat(mapping.provider()).isEqualTo("renfe");
        assertThat(mapping.feedUri()).isEqualTo(URI.create("https://ssl.renfe.com/ftransit/Fichero_CER_FOMENTO/fomento_transit.zip"));
    }

    @Test
    void shouldUseTheFeedUrlItIsGiven() {
        assertThat(new RenfeMapMapping("http://localhost/renfe.zip").feedUri()).isEqualTo(URI.create("http://localhost/renfe.zip"));
    }

    @Test
    void shouldReportOneMapOfTheMadridNucleusDescribedAsTheCercaniasMadridNetwork() {
        NetworkMapReported report = mapping.toReports(feedOf(C1)).getFirst();

        assertThat(report.provider()).isEqualTo("renfe");
        assertThat(report.externalId()).isEqualTo("10");
        assertThat(report.description().name()).isEqualTo("Renfe Cercanías Madrid");
        assertThat(report.description().timezone()).isEqualTo(ZoneId.of("Europe/Madrid"));
        assertThat(report.description().country()).isEqualTo("ES");
        assertThat(report.description().website()).isEqualTo(URI.create("https://www.renfe.com/es/es/cercanias"));
    }

    @Test
    void shouldReportOnlyTheRoutesOfTheMadridNucleusBecauseTheZipHoldsEveryNucleusOfSpain() {
        List<NetworkMapReported> reports = mapping.toReports(feedOf(BARCELONA_R1, C1));

        assertThat(reports).hasSize(1);
        assertThat(reports.getFirst().lines()).extracting(ReportedLine::externalId).containsExactly("C1");
    }

    @Test
    void shouldReportOneLineForEachLineCodeJoiningTheDirectionsAndTheVariantsOfTheSameLine() {
        List<ReportedLine> lines = mapping.toReports(feedOf(C1, C1_BACK, C4, C4A, C4B)).getFirst().lines();

        assertThat(lines).extracting(ReportedLine::externalId).containsExactly("C1", "C4");
    }

    @Test
    void shouldNameEachLineByItsCodeAndTheCleanedNameOfItsFirstRouteAndKeepItsModeAndColors() {
        List<ReportedLine> lines = mapping.toReports(feedOf(C1, C1_BACK, C4)).getFirst().lines();

        assertThat(lines).containsExactly(
                new ReportedLine("C1", new LineName("C1", "Principe Pio - Aeropuerto-T4"), TransportMode.RAIL, new LineColors("75B6E0", "FFFFFF")),
                new ReportedLine("C4", new LineName("C4", "Chamartín - Clara Campoamor - Parla"), TransportMode.RAIL, new LineColors("2C2A86", "FFFFFF")));
    }

    @Test
    void shouldReportNothingWhenTheFeedHasNoRoutesOfTheMadridNucleusSoAnEmptyOrBrokenFeedNeverReplacesTheMap() {
        assertThat(mapping.toReports(new GtfsStaticFeed(List.of()))).isEmpty();
        assertThat(mapping.toReports(feedOf(BARCELONA_R1))).isEmpty();
    }

    @Test
    void shouldExistOnlyInTheDevAndProdProfilesAsAPrimaryAdapter() {
        Profile profile = RenfeMapMapping.class.getAnnotation(Profile.class);

        assertThat(profile).isNotNull();
        assertThat(profile.value()).containsExactlyInAnyOrder("dev", "prod");
        assertThat(RenfeMapMapping.class).hasAnnotation(PrimaryAdapter.class);
    }

    private static final GeoPoint SOUTH_WEST = new GeoPoint(40.000, -3.100);
    private static final GeoPoint MIDDLE = new GeoPoint(40.001, -3.100);
    private static final GeoPoint NORTH = new GeoPoint(40.002, -3.100);
    private static final GeoPoint EAST = new GeoPoint(40.001, -3.000);
    private static final LinePath STRAIGHT = new LinePath(List.of(SOUTH_WEST, MIDDLE, NORTH));
    private static final LinePath SIDE = new LinePath(List.of(SOUTH_WEST, EAST));
    private static final LinePath FAR = new LinePath(List.of(new GeoPoint(41.0, -4.0), new GeoPoint(41.1, -4.1)));

    private static GtfsStaticFeed feedWith(Map<String, LineGeometry> geometries, GtfsRoute... routes) {
        return new GtfsStaticFeed(List.of(routes), geometries);
    }

    @Test
    void shouldAskForTheGeometryOfTheFeedBecauseRenfePublishesTheShapesOfItsLines() {
        assertThat(mapping.readsGeometry()).isTrue();
    }

    @Test
    void shouldJoinTheSimplifiedPathsOfEveryRouteOfALineAndLeaveNoneToTheLinesWithoutShapes() {
        GtfsStaticFeed feed = feedWith(Map.of(
                "10T0011C4", new LineGeometry(List.of(STRAIGHT)),
                "10T0013C4a", new LineGeometry(List.of(STRAIGHT, SIDE))), C1, C4, C4A);

        List<ReportedLine> lines = mapping.toReports(feed).getFirst().lines();

        assertThat(lines).extracting(ReportedLine::externalId).containsExactly("C1", "C4");
        assertThat(lines.getFirst().geometry()).isNull();
        assertThat(lines.getLast().geometry()).isEqualTo(new LineGeometry(List.of(new LinePath(List.of(SOUTH_WEST, NORTH)), SIDE)));
    }

    @Test
    void shouldIgnoreTheShapesOfOtherNucleiAndBoundTheMapByTheMadridLinesOnly() {
        GtfsStaticFeed feed = feedWith(Map.of(
                "10T0011C4", new LineGeometry(List.of(SIDE)),
                "51T0001R1", new LineGeometry(List.of(FAR))), C4, BARCELONA_R1);

        NetworkMapReported report = mapping.toReports(feed).getFirst();

        assertThat(report.bounds()).isEqualTo(new MapBounds(SOUTH_WEST, EAST));
    }

    @Test
    void shouldReportNoBoundsWhenNoLineHasShapes() {
        assertThat(mapping.toReports(feedWith(Map.of(), C1)).getFirst().bounds()).isNull();
    }
}
