package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.schedule;

import es.codeurjc.students.trainfyre.statistics.application.port.in.RunStatisticsCycleUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.RunStatisticsCycleCommand;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.scheduling.annotation.Scheduled;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StatisticsCycleSchedulerTest {

    private static final Instant NOW = Instant.parse("2026-03-23T09:00:00Z");

    @Mock
    private RunStatisticsCycleUseCase runStatisticsCycleUseCase;
    private StatisticsCycleScheduler scheduler;

    @BeforeEach
    void setUp() {
        scheduler = new StatisticsCycleScheduler(runStatisticsCycleUseCase, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void shouldRunTheCycleAtTheCurrentInstant() {
        when(runStatisticsCycleUseCase.execute(new RunStatisticsCycleCommand(NOW))).thenReturn(4);

        scheduler.run();

        verify(runStatisticsCycleUseCase).execute(new RunStatisticsCycleCommand(NOW));
    }

    @Test
    void shouldNotStopTheSchedulingWhenTheCycleFails() {
        when(runStatisticsCycleUseCase.execute(new RunStatisticsCycleCommand(NOW))).thenThrow(new IllegalStateException("the cycle failed"));

        assertThatCode(scheduler::run).doesNotThrowAnyException();
    }

    @Test
    void shouldWaitForTheFirstReadingsAfterAStartBecauseYesterdayIsStoredOnlyOnce() throws NoSuchMethodException {
        Scheduled schedule = StatisticsCycleScheduler.class.getMethod("run").getAnnotation(Scheduled.class);

        assertThat(schedule.initialDelayString()).isEqualTo("${trainfyre.statistics.cycle.initial-delay:PT5M}");
    }
}
