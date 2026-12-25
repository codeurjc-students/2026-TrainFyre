package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.common.domain.Occurrence;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;
import java.time.ZonedDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class OccurrenceResponseTest {

    private static final ZonedDateTime START = ZonedDateTime.parse("2026-12-25T10:00:00+01:00[Europe/Madrid]");

    @ParameterizedTest(name = "openEnded={0}")
    @ValueSource(booleans = {true, false})
    void shouldSayWhetherTheEndIsUnknownNextToTheDuration(boolean openEnded) {
        OccurrenceResponse response = OccurrenceResponse.from(new Occurrence(START, Duration.ofHours(2), openEnded));

        assertThat(response).isEqualTo(new OccurrenceResponse(START, Duration.ofHours(2), openEnded));
    }
}
