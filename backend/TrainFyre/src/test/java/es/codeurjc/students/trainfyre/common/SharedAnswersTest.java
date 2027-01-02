package es.codeurjc.students.trainfyre.common;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SharedAnswersTest {

    private static final Instant NOW = Instant.parse("2026-12-28T07:00:00Z");

    private final AtomicInteger readings = new AtomicInteger();
    private final SharedAnswers<String, Integer> answers = new SharedAnswers<>(Duration.ofSeconds(10), 100);

    private int ask(String question, Instant now) {
        return answers.get(question, now, readings::incrementAndGet);
    }

    @Test
    void shouldReadOnceForAllTheOnesWhoAskTheSameBeforeTheAnswerIsOld() {
        assertThat(ask("C5", NOW)).isEqualTo(1);
        assertThat(ask("C5", NOW.plusMillis(9_999))).isEqualTo(1);
    }

    @Test
    void shouldReadAgainWhenTheAnswerIsOldAndCountItsAgeFromThen() {
        ask("C5", NOW);

        assertThat(ask("C5", NOW.plusSeconds(10))).isEqualTo(2);
        assertThat(ask("C5", NOW.plusSeconds(19))).isEqualTo(2);
    }

    @Test
    void shouldReadEachQuestionOnItsOwn() {
        assertThat(ask("C5", NOW)).isEqualTo(1);
        assertThat(ask("C4", NOW)).isEqualTo(2);
    }

    @Test
    void shouldNotRememberAReadingThatFailed() {
        assertThatThrownBy(() -> answers.get("C5", NOW, () -> {
            throw new IllegalStateException("the database is down");
        })).isInstanceOf(IllegalStateException.class);

        assertThat(ask("C5", NOW)).isEqualTo(1);
    }

    @Test
    void shouldMakeTheOnesWhoAskAtTheSameTimeWaitForOneReading() throws Exception {
        CountDownLatch reading = new CountDownLatch(1);
        CountDownLatch finish = new CountDownLatch(1);

        try (var riders = Executors.newVirtualThreadPerTaskExecutor()) {
            var first = riders.submit(() -> answers.get("C5", NOW, () -> {
                reading.countDown();
                awaitUninterrupted(finish);
                return readings.incrementAndGet();
            }));
            assertThat(reading.await(5, TimeUnit.SECONDS)).isTrue();
            var second = riders.submit(() -> ask("C5", NOW));
            finish.countDown();

            assertThat(first.get(5, TimeUnit.SECONDS)).isEqualTo(1);
            assertThat(second.get(5, TimeUnit.SECONDS)).isEqualTo(1);
        }
    }

    private static void awaitUninterrupted(CountDownLatch latch) {
        try {
            assertThat(latch.await(5, TimeUnit.SECONDS)).isTrue();
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }
}
