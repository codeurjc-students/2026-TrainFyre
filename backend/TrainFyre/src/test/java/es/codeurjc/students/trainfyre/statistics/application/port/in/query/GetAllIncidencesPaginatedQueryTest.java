package es.codeurjc.students.trainfyre.statistics.application.port.in.query;

import es.codeurjc.students.trainfyre.common.Pageable;
import es.codeurjc.students.trainfyre.statistics.domain.IncidenceFilter;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class GetAllIncidencesPaginatedQueryTest {

    private static final int MAX_SIZE = 300;

    @Test
    void shouldAcceptAPageOfTheMaximumSize() {
        Pageable largest = new Pageable(0, MAX_SIZE);

        assertThatCode(() -> new GetAllIncidencesPaginatedQuery(largest, IncidenceFilter.NONE)).doesNotThrowAnyException();
    }

    @Test
    void shouldRejectAPageLargerThanTheMaximum() {
        Pageable tooLarge = new Pageable(0, MAX_SIZE + 1);

        assertThatIllegalArgumentException()
                .isThrownBy(() -> new GetAllIncidencesPaginatedQuery(tooLarge, IncidenceFilter.NONE))
                .withMessage("size should not be greater than 300");
    }
}
