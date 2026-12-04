package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.renfe;

import es.codeurjc.students.trainfyre.ingest.domain.LineColors;
import es.codeurjc.students.trainfyre.ingest.domain.LineName;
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
    void shouldExistOnlyInTheDevProfileAsAPrimaryAdapter() {
        Profile profile = RenfeMapMapping.class.getAnnotation(Profile.class);

        assertThat(profile).isNotNull();
        assertThat(profile.value()).containsExactly("dev");
        assertThat(RenfeMapMapping.class).hasAnnotation(PrimaryAdapter.class);
    }
}
