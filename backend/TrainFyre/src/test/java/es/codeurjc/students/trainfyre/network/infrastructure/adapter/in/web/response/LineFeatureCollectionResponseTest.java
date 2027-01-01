package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.network.domain.GeoPoint;
import es.codeurjc.students.trainfyre.network.domain.HexColor;
import es.codeurjc.students.trainfyre.network.domain.Line;
import es.codeurjc.students.trainfyre.network.domain.LineData;
import es.codeurjc.students.trainfyre.network.domain.LineColors;
import es.codeurjc.students.trainfyre.network.domain.LineGeometry;
import es.codeurjc.students.trainfyre.network.domain.LineId;
import es.codeurjc.students.trainfyre.network.domain.LineName;
import es.codeurjc.students.trainfyre.network.domain.LinePath;
import es.codeurjc.students.trainfyre.network.domain.LineType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class LineFeatureCollectionResponseTest {

    private static final LineColors COLORS = new LineColors(new HexColor("FF0000"), new HexColor("000000"));
    private static final LineGeometry GEOMETRY = new LineGeometry(List.of(new LinePath(List.of(new GeoPoint(40.4, -3.7), new GeoPoint(40.5, -3.6)))));

    private static Line line(long id, String externalId, String shortName, LineGeometry geometry) {
        return Line.reconstitute(new LineId(id), externalId, new LineData(new LineName(shortName, "Long " + shortName), LineType.METRO, COLORS, geometry, null));
    }

    @Test
    void shouldBuildAFeatureCollectionWithOneFeatureForEachLineThatHasGeometryInNaturalOrder() {
        LineFeatureCollectionResponse collection = LineFeatureCollectionResponse.from(List.of(
                line(1, "L10", "L10", GEOMETRY), line(2, "L2", "L2", GEOMETRY), line(3, "L3", "L3", null)));

        assertThat(collection.type()).isEqualTo("FeatureCollection");
        assertThat(collection.features()).extracting(LineFeatureResponse::id).containsExactly(2L, 1L);
    }

    @Test
    void shouldBuildAnEmptyFeatureCollectionWhenNoLineHasGeometry() {
        LineFeatureCollectionResponse collection = LineFeatureCollectionResponse.from(List.of(line(1, "L1", "L1", null)));

        assertThat(collection.type()).isEqualTo("FeatureCollection");
        assertThat(collection.features()).isEmpty();
    }
}
