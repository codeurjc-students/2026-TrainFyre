package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.schedule;

import es.codeurjc.students.trainfyre.statistics.application.port.in.RunStatisticsCycleUseCase;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;

@Component
@PrimaryAdapter
@ConditionalOnProperty(name = "trainfyre.statistics.cycle.enabled", havingValue = "true", matchIfMissing = true)
@AllArgsConstructor
public class StatisticsCycleScheduler {

    private final RunStatisticsCycleUseCase runStatisticsCycleUseCase;
    private final Clock clock;

    @Scheduled(
            fixedDelayString = "${trainfyre.statistics.cycle.interval:PT1H}",
            initialDelayString = "${trainfyre.statistics.cycle.initial-delay:PT1M}")
    public void run() {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
