package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.common.SliceResponse;
import es.codeurjc.students.trainfyre.network.domain.DataSource;
import es.codeurjc.students.trainfyre.network.domain.GeoPoint;
import es.codeurjc.students.trainfyre.network.domain.HexColor;
import es.codeurjc.students.trainfyre.network.domain.Line;
import es.codeurjc.students.trainfyre.network.domain.LineData;
import es.codeurjc.students.trainfyre.network.domain.LineColors;
import es.codeurjc.students.trainfyre.network.domain.LineId;
import es.codeurjc.students.trainfyre.network.domain.LineName;
import es.codeurjc.students.trainfyre.network.domain.LineType;
import es.codeurjc.students.trainfyre.network.domain.MapBounds;
import es.codeurjc.students.trainfyre.network.domain.MapId;
import es.codeurjc.students.trainfyre.network.domain.MapMetadata;
import es.codeurjc.students.trainfyre.network.domain.TransportMap;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class TransportMapResponseTest {

    private static final UUID ID = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
    private static final Instant UPDATED_AT = Instant.parse("2026-01-01T10:00:00Z");
    private static final LineColors COLORS = new LineColors(new HexColor("FF0000"), new HexColor("000000"));
    private static final Line FIRST_LINE =
            Line.reconstitute(new LineId(1L), "c10", new LineData(new LineName("C10", "Long C10"), LineType.RAIL, COLORS));
    private static final Line SECOND_LINE =
            Line.reconstitute(new LineId(2L), "c2", new LineData(new LineName("C2", "Long C2"), LineType.RAIL, COLORS));

    private static final MapMetadata METADATA = new MapMetadata(new DataSource("renfe", "cercanias-madrid"), "Cercanías Madrid", ZoneId.of("Europe/Madrid"), null, null);

    private static TransportMap map(String country, URI website, List<Line> lines) {
        MapMetadata metadata = new MapMetadata(new DataSource("renfe", "cercanias-madrid"), "Cercanías Madrid",
                ZoneId.of("Europe/Madrid"), country, website);
        return TransportMap.reconstitute(new MapId(ID), 5L, metadata, UPDATED_AT, lines);
    }

    @Test
    void shouldExposeTheMetadataAndTheLinesInNaturalOrder() {
        TransportMapResponse response =
                TransportMapResponse.from(map("ES", URI.create("https://www.renfe.com"), List.of(FIRST_LINE, SECOND_LINE)));

        assertThat(response.id()).isEqualTo(ID);
        assertThat(response.provider()).isEqualTo("renfe");
        assertThat(response.externalId()).isEqualTo("cercanias-madrid");
        assertThat(response.name()).isEqualTo("Cercanías Madrid");
        assertThat(response.timezone()).isEqualTo("Europe/Madrid");
        assertThat(response.country()).isEqualTo("ES");
        assertThat(response.website()).isEqualTo("https://www.renfe.com");
        assertThat(response.lastUpdatedAt()).isEqualTo(UPDATED_AT);
        assertThat(response.lines()).extracting(LineResponse::externalId).containsExactly("c2", "c10");
    }

    @Test
    void shouldExposeNullCountryAndWebsiteWhenTheyAreMissing() {
        TransportMapResponse response = TransportMapResponse.from(map(null, null, List.of()));

        assertThat(response.country()).isNull();
        assertThat(response.website()).isNull();
        assertThat(response.lines()).isEmpty();
    }

    @Test
    void shouldExposeTheBoundsOfTheMapWhenItHasThemAndNoneWhenItHasNot() {
        MapBounds bounds = new MapBounds(new GeoPoint(40.2, -3.9), new GeoPoint(40.6, -3.5));
        TransportMap withBounds = TransportMap.reconstitute(new MapId(ID), 5L, METADATA, bounds, UPDATED_AT, List.of());

        assertThat(TransportMapResponse.from(withBounds).bounds()).isEqualTo(new MapBoundsResponse(40.2, -3.9, 40.6, -3.5));
        assertThat(TransportMapSummaryResponse.from(withBounds).bounds()).isEqualTo(new MapBoundsResponse(40.2, -3.9, 40.6, -3.5));
        assertThat(TransportMapResponse.from(map(null, null, List.of())).bounds()).isNull();
        assertThat(TransportMapSummaryResponse.from(map(null, null, List.of())).bounds()).isNull();
    }

    @Test
    void shouldExposeTheSummaryWithoutLines() {
        TransportMapSummaryResponse response = TransportMapSummaryResponse.from(
                map("ES", URI.create("https://www.renfe.com"), List.of(FIRST_LINE)));

        assertThat(response).isEqualTo(new TransportMapSummaryResponse(ID, "renfe", "cercanias-madrid",
                "Cercanías Madrid", "Europe/Madrid", "ES", "https://www.renfe.com", null, UPDATED_AT));
    }

    @Test
    void shouldConvertEachMapOfASliceKeepingItsPageAndWhetherAnotherFollows() {
        SliceResponse<TransportMap> slice = new SliceResponse<>(List.of(map(null, null, List.of())), 2, true);

        SliceResponse<TransportMapSummaryResponse> response = TransportMapSummaryResponse.fromSlice(slice);

        assertThat(response.content()).containsExactly(TransportMapSummaryResponse.from(map(null, null, List.of())));
        assertThat(response.page()).isEqualTo(2);
        assertThat(response.hasNext()).isTrue();
    }

    @Test
    void shouldConvertAnEmptySlice() {
        SliceResponse<TransportMapSummaryResponse> response =
                TransportMapSummaryResponse.fromSlice(new SliceResponse<>(List.of(), 4, false));

        assertThat(response.content()).isEmpty();
        assertThat(response.page()).isEqualTo(4);
        assertThat(response.hasNext()).isFalse();
    }
}
