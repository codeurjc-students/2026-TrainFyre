package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.renfe;

import es.codeurjc.students.trainfyre.ingest.domain.GeoPoint;
import es.codeurjc.students.trainfyre.ingest.domain.LineColors;
import es.codeurjc.students.trainfyre.ingest.domain.LineGeometry;
import es.codeurjc.students.trainfyre.ingest.domain.LineName;
import es.codeurjc.students.trainfyre.ingest.domain.LinePath;
import es.codeurjc.students.trainfyre.ingest.domain.MapBounds;
import es.codeurjc.students.trainfyre.ingest.domain.MapDescription;
import es.codeurjc.students.trainfyre.ingest.domain.NetworkMapReported;
import es.codeurjc.students.trainfyre.ingest.domain.ReportedLine;
import es.codeurjc.students.trainfyre.ingest.domain.TransportMode;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsRoute;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticFeed;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.context.annotation.Profile;

import java.net.URI;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticFixtures.stop;
import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticFixtures.stopsOfALine;
import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticFixtures.stopsOfRoutes;
import static org.assertj.core.api.Assertions.assertThat;

class RenfeMapMappingTest {

    private static final String PADDED_C1 = "Principe Pio                            -Aeropuerto-T4";
    private static final GtfsRoute C1 = new GtfsRoute("10T0001C1", "C1", PADDED_C1, "2", "75B6E0", "FFFFFF");
    private static final GtfsRoute C1_BACK = new GtfsRoute("10T0002C1", "C1", "Aeropuerto-T4                           -Principe Pio", "2", "75B6E0", "FFFFFF");
    private static final GtfsRoute C4 = new GtfsRoute("10T0011C4", "C4", "Chamartín - Clara Campoamor             -Parla", "2", "2C2A86", "FFFFFF");
    private static final GtfsRoute C4A = new GtfsRoute("10T0013C4a", "C4a", "Alcobendas-S.Sebast. de los Reyes       -Parla", "2", "2C2A86", "FFFFFF");
    private static final GtfsRoute C4B = new GtfsRoute("10T0015C4b", "C4b", "Colmenar Viejo                          -Parla", "2", "2C2A86", "FFFFFF");
    private static final GtfsRoute BARCELONA_R1 = new GtfsRoute("51T0001R1", "R1", "Molins de Rei-L'Hospitalet", "2", "70B3E0", "FFFFFF");
    private static final GtfsRoute BILBAO_C1 = new GtfsRoute("60T0001C1", "C1", "Abando                                  -Santurtzi", "2", "D7001E", "FFFFFF");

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
    void shouldReportOneMapForEachNucleusOfTheZipWithOnlyItsOwnLines() {
        List<NetworkMapReported> reports = mapping.toReports(feedOf(C1, BILBAO_C1, BARCELONA_R1, C4));

        assertThat(reports).extracting(NetworkMapReported::provider).containsOnly("renfe");
        assertThat(reports).extracting(NetworkMapReported::externalId).containsExactly("10", "60", "51");
        assertThat(reports).extracting(report -> report.lines().stream().map(line -> line.name().longName()).toList()).containsExactly(
                List.of("Principe Pio - Aeropuerto-T4", "Chamartín - Clara Campoamor - Parla"),
                List.of("Abando - Santurtzi"),
                List.of("Molins de Rei-L'Hospitalet"));
    }

    @Test
    void shouldDescribeTheMapOfANucleusAsASpanishNetworkOfRenfe() {
        NetworkMapReported report = mapping.toReports(feedOf(C1)).getFirst();

        assertThat(report.description()).isEqualTo(new MapDescription(
                "Renfe Cercanías Madrid", ZoneId.of("Europe/Madrid"), "ES", URI.create("https://www.renfe.com/es/es/cercanias")));
    }

    @ParameterizedTest(name = "{0}: {1}")
    @CsvSource({
            "10, Renfe Cercanías Madrid", "20, Renfe Cercanías Asturias", "30, Renfe Cercanías Sevilla", "31, Renfe Cercanías Cádiz",
            "32, Renfe Cercanías Málaga", "40, Renfe Cercanías Valencia", "41, Renfe Cercanías Murcia/Alicante",
            "45, Renfe Cercanías Cartagena", "46, Renfe Cercanías Ferrol", "47, Renfe Cercanías León", "51, Rodalies de Catalunya",
            "60, Renfe Cercanías Bilbao", "61, Renfe Cercanías San Sebastián", "62, Renfe Cercanías Santander", "70, Renfe Cercanías Zaragoza"})
    void shouldNameTheMapOfEachKnownNucleusAsRidersKnowIt(String nucleus, String name) {
        GtfsRoute route = new GtfsRoute(nucleus + "T0001C1", "C1", "Norte -Sur", "2", "D7001E", "FFFFFF");

        assertThat(mapping.toReports(feedOf(route)).getFirst().description().name()).isEqualTo(name);
    }

    @Test
    void shouldAlsoReportANucleusThatRenfeAddsLaterNamedByItsFirstLineBecauseTheZipDoesNotNameTheNuclei() {
        GtfsRoute added = new GtfsRoute("99T0001C1", "C1", "Valladolid                              -Palencia", "2", "D7001E", "FFFFFF");

        NetworkMapReported report = mapping.toReports(feedOf(added)).getFirst();

        assertThat(report.externalId()).isEqualTo("99");
        assertThat(report.description().name()).isEqualTo("Renfe Cercanías Valladolid - Palencia");
    }

    @Test
    void shouldLeaveOutTheCodesOfTheZipThatAreNotLinesForARider() {
        GtfsRoute replacementBus = new GtfsRoute("47T0009BUS", "BUS", "León                                    -Asunción-Universidad", "3", "D7001E", "FFFFFF");
        GtfsRoute unnamed = new GtfsRoute("40T0057ER24", "ER24", "                                        -Xativa", "3", "FFFFFF", "FFFFFF");

        assertThat(mapping.toReports(feedOf(replacementBus, unnamed))).isEmpty();
    }

    @Test
    void shouldKeepALineThatRunsByBusForNowBecauseItsRidersStillKnowItByItsCode() {
        GtfsRoute murciaC2 = new GtfsRoute("41T0026C2", "C2", "Murcia del Carmen                       -Lorca-Sutullena", "3", "E93CAC", "FFFFFF");

        assertThat(mapping.toReports(feedOf(murciaC2)).getFirst().lines()).containsExactly(
                new ReportedLine("C2", new LineName("C2", "Murcia del Carmen - Lorca-Sutullena"), TransportMode.BUS, new LineColors("E93CAC", "FFFFFF")));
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
    void shouldReportNothingAboutANucleusThatTheFeedDoesNotHoldSoAnEmptyOrPartialFeedNeverReplacesItsMap() {
        assertThat(mapping.toReports(new GtfsStaticFeed(List.of()))).isEmpty();
        assertThat(mapping.toReports(feedOf(BARCELONA_R1))).extracting(NetworkMapReported::externalId).containsExactly("51");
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
    void shouldBoundEachMapByTheLinesOfItsOwnNucleusOnly() {
        GtfsStaticFeed feed = feedWith(Map.of(
                "10T0011C4", new LineGeometry(List.of(SIDE)),
                "51T0001R1", new LineGeometry(List.of(FAR))), C4, BARCELONA_R1);

        assertThat(mapping.toReports(feed)).extracting(NetworkMapReported::bounds)
                .containsExactly(new MapBounds(SOUTH_WEST, EAST), new MapBounds(new GeoPoint(41.0, -4.1), new GeoPoint(41.1, -4.0)));
    }

    @Test
    void shouldReportNoBoundsWhenNoLineHasShapes() {
        assertThat(mapping.toReports(feedWith(Map.of(), C1)).getFirst().bounds()).isNull();
    }

    @Test
    void shouldReportTheStopsOfEachLineAndTheOnesOfTheMap() {
        NetworkMapReported report = mapping.toReports(new GtfsStaticFeed(List.of(C4, C4A, C1), Map.of(), stopsOfRoutes("10T0013C4a"))).getFirst();

        assertThat(report.stops()).containsExactly(stop("A"), stop("B"));
        assertThat(report.lines().getFirst().stops()).isEqualTo(stopsOfALine());
        assertThat(report.lines().getLast().stops()).isNull();
    }
}
