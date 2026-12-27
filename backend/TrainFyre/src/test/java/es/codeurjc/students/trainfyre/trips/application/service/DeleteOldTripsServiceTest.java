package es.codeurjc.students.trainfyre.trips.application.service;

import es.codeurjc.students.trainfyre.trips.application.port.out.TripPort;
import es.codeurjc.students.trainfyre.trips.domain.TripRetention;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DeleteOldTripsServiceTest {

    @Test
    void shouldDeleteTheTripsWhoseDetailIsNotKeptAnyMoreAndTellHowMany() {
        TripPort tripPort = mock(TripPort.class);
        when(tripPort.deleteBefore(LocalDate.of(2027, 1, 1))).thenReturn(40);

        int deleted = new DeleteOldTripsService(tripPort, new TripRetention(7)).execute(Instant.parse("2027-01-08T10:00:00Z"));

        assertThat(deleted).isEqualTo(40);
    }
}
