package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.emtmadrid;

import es.codeurjc.students.trainfyre.ingest.domain.LineColors;
import es.codeurjc.students.trainfyre.ingest.domain.LineName;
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
    void shouldReportNothingWhenTheFeedHasNoRoutesSoAnEmptyOrBrokenFeedNeverReplacesTheMap() {
        assertThat(mapping.toReports(new GtfsStaticFeed(List.of()))).isEmpty();
    }

    @Test
    void shouldExistOnlyInTheDevProfileAsAPrimaryAdapter() {
        Profile profile = EmtMadridMapMapping.class.getAnnotation(Profile.class);

        assertThat(profile).isNotNull();
        assertThat(profile.value()).containsExactly("dev");
        assertThat(EmtMadridMapMapping.class).hasAnnotation(org.jmolecules.architecture.hexagonal.PrimaryAdapter.class);
    }
}
