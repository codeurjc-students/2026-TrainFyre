package es.codeurjc.students.trainfyre.statistics.application;

import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetLineStatisticsQuery;
import es.codeurjc.students.trainfyre.statistics.domain.Granularity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.LocalDate;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GetLineStatisticsQueryTest {

    private static final UUID MAP_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final LocalDate DAY = LocalDate.of(2026, 3, 18);

    @ParameterizedTest(name = "{0}")
    @MethodSource("nullArguments")
    void shouldThrowNullPointerExceptionWhenAnArgumentIsNull(String name, Executable creation) {
        assertThatThrownBy(creation::execute).isInstanceOf(NullPointerException.class);
    }

    static Stream<Arguments> nullArguments() {
        return Stream.of(
                Arguments.of("null map id", (Executable) () -> new GetLineStatisticsQuery(null, Granularity.MONTH, DAY)),
                Arguments.of("null granularity", (Executable) () -> new GetLineStatisticsQuery(MAP_ID, null, DAY)),
                Arguments.of("null date", (Executable) () -> new GetLineStatisticsQuery(MAP_ID, Granularity.MONTH, null)));
    }

    @Test
    void shouldKeepTheMapIdTheGranularityAndTheDate() {
        GetLineStatisticsQuery query = new GetLineStatisticsQuery(MAP_ID, Granularity.MONTH, DAY);

        assertThat(query.mapId()).isEqualTo(MAP_ID);
        assertThat(query.granularity()).isEqualTo(Granularity.MONTH);
        assertThat(query.date()).isEqualTo(DAY);
    }
}
