package es.codeurjc.students.trainfyre.statistics.application;

import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetStatisticRangeQuery;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GetStatisticRangeQueryTest {

    @Test
    void shouldKeepTheMapId() {
        UUID mapId = UUID.fromString("00000000-0000-0000-0000-000000000001");

        assertThat(new GetStatisticRangeQuery(mapId).mapId()).isEqualTo(mapId);
    }

    @Test
    void shouldThrowNullPointerExceptionWhenTheMapIdIsNull() {
        assertThatThrownBy(() -> new GetStatisticRangeQuery(null)).isInstanceOf(NullPointerException.class);
    }
}
