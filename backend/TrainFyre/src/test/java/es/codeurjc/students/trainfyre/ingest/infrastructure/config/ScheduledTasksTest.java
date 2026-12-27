package es.codeurjc.students.trainfyre.ingest.infrastructure.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.task.TaskSchedulingAutoConfiguration;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.scheduling.TaskScheduler;

import java.time.Instant;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/** With the configuration of the application, because by default Spring runs all the scheduled tasks in one thread. */
class ScheduledTasksTest {

    private final ApplicationContextRunner application = new ApplicationContextRunner()
            .withInitializer(new ConfigDataApplicationContextInitializer())
            .withConfiguration(AutoConfigurations.of(TaskSchedulingAutoConfiguration.class))
            .withUserConfiguration(IngestConfiguration.class);

    @Test
    void shouldReadTheTrainsWhileTheMapsTheIncidencesAndTheStatisticsTakeLong() {
        application.run(context -> {
            TaskScheduler scheduler = context.getBean(TaskScheduler.class);
            CountDownLatch slowTasksEnd = new CountDownLatch(1);
            CountDownLatch trainsRead = new CountDownLatch(1);

            for (int slowTask = 0; slowTask < 3; slowTask++) {
                scheduler.schedule(() -> awaitQuietly(slowTasksEnd), Instant.now());
            }
            scheduler.schedule(trainsRead::countDown, Instant.now());

            assertThat(trainsRead.await(5, TimeUnit.SECONDS)).isTrue();
            slowTasksEnd.countDown();
        });
    }

    private static void awaitQuietly(CountDownLatch latch) {
        try {
            latch.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
