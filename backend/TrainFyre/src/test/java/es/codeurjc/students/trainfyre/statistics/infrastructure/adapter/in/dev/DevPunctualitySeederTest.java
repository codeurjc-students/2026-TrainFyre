package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.dev;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.common.domain.LineSource;
import es.codeurjc.students.trainfyre.network.domain.event.SynchronizedLine;
import es.codeurjc.students.trainfyre.network.domain.event.TransportMapSynchronized;
import es.codeurjc.students.trainfyre.statistics.application.port.out.LineServiceDayPort;
import es.codeurjc.students.trainfyre.statistics.domain.LineServiceDay;
import es.codeurjc.students.trainfyre.statistics.domain.LineServiceDayId;
import es.codeurjc.students.trainfyre.statistics.domain.ServiceDetailRetention;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DevPunctualitySeederTest {

    private static final LocalDate YESTERDAY = LocalDate.of(2026, 12, 15);
    private static final ServiceDetailRetention A_WEEK = new ServiceDetailRetention(7);

    @Mock
    private LineServiceDayPort lineServiceDayPort;

    private static TransportMapSynchronized mapOf(String provider, String externalId) {
        return new TransportMapSynchronized(UUID.randomUUID(), provider, externalId, "Madrid", ZoneId.of("Europe/Madrid"),
                List.of(new SynchronizedLine(1L, "C1", "C1"), new SynchronizedLine(2L, "C4", "C4")));
    }

    private static LineServiceDayId dayOf(String line, LocalDate date) {
        return new LineServiceDayId(new LineSource(new DataSource("renfe", "10"), line), date);
    }

    private void seedAt(String now, TransportMapSynchronized event) {
        new DevPunctualitySeeder(lineServiceDayPort, A_WEEK, Clock.fixed(Instant.parse(now), ZoneOffset.UTC)).onTransportMapSynchronized(event);
    }

    private List<LineServiceDay> savedDays(int times) {
        ArgumentCaptor<LineServiceDay> days = ArgumentCaptor.forClass(LineServiceDay.class);
        verify(lineServiceDayPort, times(times)).save(days.capture());
        return days.getAllValues();
    }

    @Test
    void shouldCreateTheDaysOfEachLineOfRenfeThatAreOver() {
        seedAt("2026-12-16T10:00:00Z", mapOf("renfe", "10"));

        assertThat(savedDays(2 * DevPunctualitySeeder.DAYS)).extracting(LineServiceDay::getId)
                .contains(dayOf("C1", YESTERDAY), dayOf("C4", YESTERDAY), dayOf("C4", YESTERDAY.minusDays(DevPunctualitySeeder.DAYS - 1L)))
                .doesNotContain(dayOf("C1", YESTERDAY.plusDays(1)))
                .doesNotHaveDuplicates();
    }

    @Test
    void shouldSumUpTheDaysWhoseDetailIsNotKeptAnyMore() {
        seedAt("2026-12-16T10:00:00Z", mapOf("renfe", "10"));

        assertThat(savedDays(2 * DevPunctualitySeeder.DAYS)).allSatisfy(day -> {
            assertThat(day.isCompacted()).isEqualTo(day.getId().serviceDate().isBefore(LocalDate.of(2026, 12, 9)));
            assertThat(day.hasKnownTrips()).isTrue();
        });
    }

    @Test
    void shouldCreateNothingForAProviderThatDoesNotSayWhereItsVehiclesAre() {
        seedAt("2026-12-16T10:00:00Z", mapOf("emt-madrid", "madrid"));

        verify(lineServiceDayPort, never()).save(any());
    }

    @Test
    void shouldLeaveAsTheyAreTheDaysThatAlreadyExist() {
        when(lineServiceDayPort.findById(any())).thenReturn(Optional.empty());
        when(lineServiceDayPort.findById(dayOf("C4", YESTERDAY))).thenReturn(Optional.of(LineServiceDay.of(dayOf("C4", YESTERDAY))));

        seedAt("2026-12-16T10:00:00Z", mapOf("renfe", "10"));

        assertThat(savedDays(2 * DevPunctualitySeeder.DAYS - 1)).extracting(LineServiceDay::getId).doesNotContain(dayOf("C4", YESTERDAY));
    }

    @Test
    void shouldCountTheDaysInTheZoneOfTheMap() {
        seedAt("2026-12-15T23:30:00Z", mapOf("renfe", "10"));

        assertThat(savedDays(2 * DevPunctualitySeeder.DAYS)).extracting(LineServiceDay::getId).contains(dayOf("C1", YESTERDAY));
    }
}
