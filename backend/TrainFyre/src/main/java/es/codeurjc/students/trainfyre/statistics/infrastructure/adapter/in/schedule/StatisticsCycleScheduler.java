package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.schedule;

import es.codeurjc.students.trainfyre.statistics.application.port.in.RunStatisticsCycleUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.RunStatisticsCycleCommand;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;

/**
 * Runs the statistics cycle every hour, so a day is generated soon after it ends in the zone of each map and a cycle
 * that failed or was missed is recovered by the next one. A failure is logged and does not stop the scheduling.
 * After a start it waits for the first readings of the providers, because the statistics of a day are stored only once.
 * It can be turned off with {@code trainfyre.statistics.cycle.enabled=false}.
 */
@Slf4j
@Component
@PrimaryAdapter
@ConditionalOnProperty(name = "trainfyre.statistics.cycle.enabled", havingValue = "true", matchIfMissing = true)
@AllArgsConstructor
public class StatisticsCycleScheduler {

    private final RunStatisticsCycleUseCase runStatisticsCycleUseCase;
    private final Clock clock;

    @Scheduled(
            fixedDelayString = "${trainfyre.statistics.cycle.interval:PT1H}",
            initialDelayString = "${trainfyre.statistics.cycle.initial-delay:PT5M}")
    public void run() {
        try {
            int stored = runStatisticsCycleUseCase.execute(new RunStatisticsCycleCommand(clock.instant()));
            log.info("Statistics cycle done: {} statistics stored", stored);
        } catch (RuntimeException failure) {
            log.error("The statistics cycle failed", failure);
        }
    }
}
