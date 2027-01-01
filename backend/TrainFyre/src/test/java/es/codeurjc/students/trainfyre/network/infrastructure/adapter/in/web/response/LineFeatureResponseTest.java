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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LineFeatureResponseTest {

    private static final LineColors COLORS = new LineColors(new HexColor("#ff0000"), new HexColor("000000"));
    private static final LineGeometry GEOMETRY = new LineGeometry(List.of(
            new LinePath(List.of(new GeoPoint(40.4, -3.7), new GeoPoint(40.5, -3.6))),
            new LinePath(List.of(new GeoPoint(41.0, -4.0), new GeoPoint(41.1, -4.1)))));
    private static final Line LINE = Line.reconstitute(new LineId(7L), "c-1", new LineData(new LineName("C1", "Cercanías C1"), LineType.RAIL, COLORS, GEOMETRY, null));

    @Test
    void shouldWriteTheGeometryAsAGeoJsonMultiLineStringWithLongitudeBeforeLatitude() {
        GeoJsonGeometryResponse geometry = GeoJsonGeometryResponse.from(GEOMETRY);

        assertThat(geometry.type()).isEqualTo("MultiLineString");
        assertThat(geometry.coordinates()).isEqualTo(List.of(
                List.of(List.of(-3.7, 40.4), List.of(-3.6, 40.5)),
                List.of(List.of(-4.0, 41.0), List.of(-4.1, 41.1))));
    }

    @Test
    void shouldBuildAGeoJsonFeatureWithTheLineAsItsPropertiesAndItsGeometry() {
        LineFeatureResponse feature = LineFeatureResponse.from(LINE);

        assertThat(feature.type()).isEqualTo("Feature");
        assertThat(feature.id()).isEqualTo(7L);
        assertThat(feature.properties()).isEqualTo(new LineFeatureResponse.Properties(
                7L, "c-1", "C1", "Cercanías C1", LineType.RAIL, "FF0000", "000000"));
        assertThat(feature.geometry()).isEqualTo(GeoJsonGeometryResponse.from(GEOMETRY));
    }

    @Test
    void shouldRejectALineWithoutGeometry() {
        Line line = Line.reconstitute(new LineId(8L), "c-2", new LineData(new LineName("C2", "Cercanías C2"), LineType.RAIL, COLORS));

        assertThatThrownBy(() -> LineFeatureResponse.from(line)).isInstanceOf(IllegalArgumentException.class);
    }
}
