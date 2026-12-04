package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.metromadrid;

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

class MetroMadridMapMappingTest {

    private static final GtfsStaticFeed FEED = new GtfsStaticFeed(List.of(
            new GtfsRoute("4__1___", "1", "Pinar de Chamartín-Valdecarros", "1", "2DBEF0", "FFFFFF"),
            new GtfsRoute("4__R___", "R", "Opera-Príncipe Pío", "1", "FFFFFF", "005AA9")));

    private final MetroMadridMapMapping mapping = new MetroMadridMapMapping(MetroMadridMapMapping.DEFAULT_FEED_URL);

    @Test
    void shouldAttributeTheReportsToMetroMadridAndReadTheGtfsOfTheConsortium() {
        assertThat(mapping.provider()).isEqualTo("metro-madrid");
        assertThat(mapping.feedUri()).isEqualTo(URI.create(
                "https://crtm.maps.arcgis.com/sharing/rest/content/items/5c7f2951962540d69ffe8f640d94c246/data"));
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
    void shouldReportOnlyOneMapWithAllTheRoutesAsMetroLinesByRouteId() {
        List<NetworkMapReported> reports = mapping.toReports(FEED);

        assertThat(reports).hasSize(1);
        assertThat(reports.getFirst().lines()).containsExactly(
                new ReportedLine("4__1___", new LineName("1", "Pinar de Chamartín-Valdecarros"), TransportMode.METRO, new LineColors("2DBEF0", "FFFFFF")),
                new ReportedLine("4__R___", new LineName("R", "Opera-Príncipe Pío"), TransportMode.METRO, new LineColors("FFFFFF", "005AA9")));
    }

    @Test
    void shouldReportNothingWhenTheFeedHasNoRoutesSoAnEmptyOrBrokenFeedNeverReplacesTheMap() {
        assertThat(mapping.toReports(new GtfsStaticFeed(List.of()))).isEmpty();
    }

    @Test
    void shouldExistOnlyInTheDevProfileAsAPrimaryAdapter() {
        Profile profile = MetroMadridMapMapping.class.getAnnotation(Profile.class);

        assertThat(profile).isNotNull();
        assertThat(profile.value()).containsExactly("dev");
        assertThat(MetroMadridMapMapping.class).hasAnnotation(PrimaryAdapter.class);
    }
}
