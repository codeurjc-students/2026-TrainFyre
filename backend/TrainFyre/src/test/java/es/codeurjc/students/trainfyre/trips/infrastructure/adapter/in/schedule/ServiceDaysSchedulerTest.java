package es.codeurjc.students.trainfyre.trips.infrastructure.adapter.in.schedule;

import es.codeurjc.students.trainfyre.trips.application.port.in.CloseServiceDaysUseCase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.context.annotation.Profile;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ServiceDaysSchedulerTest {

    private static final Instant NOW = Instant.parse("2027-01-08T10:00:00Z");

    private final CloseServiceDaysUseCase closeServiceDays = mock(CloseServiceDaysUseCase.class);
    private final ServiceDaysScheduler scheduler = new ServiceDaysScheduler(closeServiceDays, Clock.fixed(NOW, ZoneOffset.UTC));

    @ParameterizedTest(name = "{0} old trips")
    @ValueSource(ints = {0, 40})
    void shouldCloseTheDaysAtTheCurrentInstant(int deleted) {
        when(closeServiceDays.execute(NOW)).thenReturn(deleted);

        scheduler.closeServiceDays();

        verify(closeServiceDays).execute(NOW);
    }

    @Test
    void shouldNotFailWhenTheDatabaseDoesNotAnswer() {
        when(closeServiceDays.execute(NOW)).thenThrow(new IllegalStateException("the database is down"));

        assertThatCode(scheduler::closeServiceDays).doesNotThrowAnyException();
    }

    @Test
    void shouldExistOnlyInTheDevAndProdProfiles() {
        assertThat(ServiceDaysScheduler.class.getAnnotation(Profile.class).value()).containsExactlyInAnyOrder("dev", "prod");
    }
}
