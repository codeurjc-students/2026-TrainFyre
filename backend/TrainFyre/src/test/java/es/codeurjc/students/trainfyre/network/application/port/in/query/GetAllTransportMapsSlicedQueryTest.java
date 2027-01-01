package es.codeurjc.students.trainfyre.network.application.port.in.query;

import es.codeurjc.students.trainfyre.common.Pageable;
import es.codeurjc.students.trainfyre.network.domain.LineId;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GetAllTransportMapsSlicedQueryTest {

    private static final Pageable PAGEABLE = new Pageable(0, 20);

    @Test
    void shouldThrowNullPointerExceptionWhenPageableIsNull() {
        assertThatThrownBy(() -> new GetAllTransportMapsSlicedQuery(null, Set.of()))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldThrowNullPointerExceptionWhenLinesAreNull() {
        assertThatThrownBy(() -> new GetAllTransportMapsSlicedQuery(PAGEABLE, null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldExposeTheGivenValuesWhenTheyAreProvided() {
        var query = new GetAllTransportMapsSlicedQuery(PAGEABLE, Set.of(new LineId(7L)));

        assertThat(query.pageable()).isEqualTo(PAGEABLE);
        assertThat(query.lines()).containsExactly(new LineId(7L));
    }
}
