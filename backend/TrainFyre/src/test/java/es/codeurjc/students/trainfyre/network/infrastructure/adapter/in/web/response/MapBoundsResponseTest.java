package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.network.domain.GeoPoint;
import es.codeurjc.students.trainfyre.network.domain.MapBounds;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MapBoundsResponseTest {

    @Test
    void shouldExposeEachEdgeByNameSoTheOrderOfTheCornersCannotBeMixedUp() {
        MapBounds bounds = new MapBounds(new GeoPoint(40.2, -3.9), new GeoPoint(40.6, -3.5));

        assertThat(MapBoundsResponse.from(bounds)).isEqualTo(new MapBoundsResponse(40.2, -3.9, 40.6, -3.5));
    }
}
