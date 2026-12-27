package es.codeurjc.students.trainfyre.trips.infrastructure.adapter.in.schedule;

import es.codeurjc.students.trainfyre.trips.application.port.in.DeleteOldTripsUseCase;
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

class OldTripsSchedulerTest {

    private static final Instant NOW = Instant.parse("2027-01-08T10:00:00Z");

    private final DeleteOldTripsUseCase deleteOldTrips = mock(DeleteOldTripsUseCase.class);
    private final OldTripsScheduler scheduler = new OldTripsScheduler(deleteOldTrips, Clock.fixed(NOW, ZoneOffset.UTC));

    @ParameterizedTest(name = "{0} old trips")
    @ValueSource(ints = {0, 40})
    void shouldDeleteTheOldTripsAtTheCurrentInstant(int deleted) {
        when(deleteOldTrips.execute(NOW)).thenReturn(deleted);

        scheduler.deleteOldTrips();

        verify(deleteOldTrips).execute(NOW);
    }

    @Test
    void shouldNotFailWhenTheDatabaseDoesNotAnswer() {
        when(deleteOldTrips.execute(NOW)).thenThrow(new IllegalStateException("the database is down"));

        assertThatCode(scheduler::deleteOldTrips).doesNotThrowAnyException();
    }

    @Test
    void shouldExistOnlyInTheDevAndProdProfiles() {
        assertThat(OldTripsScheduler.class.getAnnotation(Profile.class).value()).containsExactlyInAnyOrder("dev", "prod");
    }
}
