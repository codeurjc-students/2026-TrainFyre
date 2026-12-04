package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfsstatic;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

class GtfsStaticFeedTest {

    private static final String HEADER = "route_id,agency_id,route_short_name,route_long_name,route_desc,route_type,route_url,route_color,route_text_color";

    static byte[] zip(Map<String, String> files) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            for (Map.Entry<String, String> file : files.entrySet()) {
                zip.putNextEntry(new ZipEntry(file.getKey()));
                zip.write(file.getValue().getBytes(StandardCharsets.UTF_8));
                zip.closeEntry();
            }
        }
        return bytes.toByteArray();
    }

    private static GtfsStaticFeed readRoutes(String... rows) throws IOException {
        return GtfsStaticFeed.read(zip(Map.of("routes.txt", HEADER + "\n" + String.join("\n", rows) + "\n")));
    }

    @Test
    void shouldReadEveryRouteInTheOrderOfTheFile() throws IOException {
        GtfsStaticFeed feed = readRoutes(
                "001,EMT,1,Plaza de Cristo Rey - Prosperidad,,3,https://www.emtmadrid.es/EMTBUS/Mi-linea?linea=1,0178BC,FFFFFF",
                "N1,EMT,N1,Plaza de Cibeles - Hortaleza,,3,,0178BC,FFFFFF");

        assertThat(feed.routes()).containsExactly(
                new GtfsRoute("001", "1", "Plaza de Cristo Rey - Prosperidad", "3", "0178BC", "FFFFFF"),
                new GtfsRoute("N1", "N1", "Plaza de Cibeles - Hortaleza", "3", "0178BC", "FFFFFF"));
    }

    @Test
    void shouldReadAFileWithAByteOrderMarkAndWindowsLineEndings() throws IOException {
        String routes = "\uFEFF" + HEADER + "\r\n001,EMT,1,Name,,3,,0178BC,FFFFFF\r\n";

        GtfsStaticFeed feed = GtfsStaticFeed.read(zip(Map.of("routes.txt", routes)));

        assertThat(feed.routes()).containsExactly(new GtfsRoute("001", "1", "Name", "3", "0178BC", "FFFFFF"));
    }

    @Test
    void shouldReadQuotedValuesWithCommasAndDoubledQuotes() throws IOException {
        GtfsStaticFeed feed = readRoutes("R1,EMT,\"1,5\",\"Plaza \"\"Mayor\"\", Centro\",,3,,,");

        assertThat(feed.routes()).extracting(GtfsRoute::shortName, GtfsRoute::longName)
                .containsExactly(tuple("1,5", "Plaza \"Mayor\", Centro"));
    }

    @Test
    void shouldReadByTheNameOfTheColumnsWhateverTheirOrderAndLeaveTheMissingOnesEmpty() throws IOException {
        String routes = "route_long_name,route_id,route_type\nLong name,R1,2\n";

        GtfsStaticFeed feed = GtfsStaticFeed.read(zip(Map.of("routes.txt", routes)));

        assertThat(feed.routes()).containsExactly(new GtfsRoute("R1", null, "Long name", "2", null, null));
    }

    @Test
    void shouldTreatEmptyValuesAsMissing() throws IOException {
        GtfsStaticFeed feed = readRoutes("R1,EMT,,Long name,,3,,,");

        assertThat(feed.routes()).containsExactly(new GtfsRoute("R1", null, "Long name", "3", null, null));
    }

    @Test
    void shouldSkipTheRowsWithoutRouteIdAndTheBlankLines() throws IOException {
        GtfsStaticFeed feed = readRoutes("", ",EMT,1,No id,,3,,,", "R1,EMT,1,Name,,3,,,");

        assertThat(feed.routes()).extracting(GtfsRoute::routeId).containsExactly("R1");
    }

    @Test
    void shouldKeepTheFirstRouteWhenARouteIdIsRepeated() throws IOException {
        GtfsStaticFeed feed = readRoutes("R1,EMT,1,First,,3,,,", "R1,EMT,1,Second,,3,,,");

        assertThat(feed.routes()).extracting(GtfsRoute::longName).containsExactly("First");
    }

    @Test
    void shouldReadAFeedWithNoRoutesBelowTheHeader() throws IOException {
        assertThat(readRoutes().routes()).isEmpty();
    }

    @Test
    void shouldFindTheRoutesAmongTheOtherFilesOfTheZip() throws IOException {
        Map<String, String> files = new LinkedHashMap<>();
        files.put("agency.txt", "agency_id,agency_name\nEMT,EMT\n");
        files.put("stops.txt", "stop_id,stop_name\n1,Stop\n");
        files.put("routes.txt", HEADER + "\nR1,EMT,1,Name,,3,,,\n");

        assertThat(GtfsStaticFeed.read(zip(files)).routes()).extracting(GtfsRoute::routeId).containsExactly("R1");
    }

    @Test
    void shouldFailWhenTheZipHasNoRoutesFile() throws IOException {
        byte[] zip = zip(Map.of("agency.txt", "agency_id\nEMT\n"));

        assertThatThrownBy(() -> GtfsStaticFeed.read(zip)).isInstanceOf(IOException.class).hasMessageContaining("routes.txt");
    }

    @Test
    void shouldFailWhenTheRoutesFileHasNoRouteIdColumn() throws IOException {
        byte[] zip = zip(Map.of("routes.txt", "route_short_name\n1\n"));

        assertThatThrownBy(() -> GtfsStaticFeed.read(zip)).isInstanceOf(IOException.class).hasMessageContaining("route_id");
    }

    @Test
    void shouldFailWhenTheBytesAreNotAZip() {
        assertThatThrownBy(() -> GtfsStaticFeed.read("not a zip".getBytes(StandardCharsets.UTF_8))).isInstanceOf(IOException.class);
    }
}
