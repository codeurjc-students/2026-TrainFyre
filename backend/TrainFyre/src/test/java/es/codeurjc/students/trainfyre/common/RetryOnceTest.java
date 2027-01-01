package es.codeurjc.students.trainfyre.common;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.ArrayDeque;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Queue;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RetryOnceTest {

    private static class Conflict extends RuntimeException {
    }

    private static class AnotherConflict extends RuntimeException {
    }

    private static class SpecificConflict extends Conflict {
    }

    private final AtomicInteger attempts = new AtomicInteger();

    /** An action that fails in its first attempts and then says in which one it is. */
    private Supplier<Integer> failingWith(RuntimeException... failures) {
        Queue<RuntimeException> pending = new ArrayDeque<>(List.of(failures));

        return () -> {
            attempts.incrementAndGet();
            if (!pending.isEmpty()) throw pending.remove();
            return attempts.get();
        };
    }

    @Test
    void shouldNotRepeatWhatGoesWell() {
        assertThat(RetryOnce.on(failingWith(), Conflict.class)).isEqualTo(1);
        assertThat(attempts).hasValue(1);
    }

    static Stream<RuntimeException> conflicts() {
        return Stream.of(new Conflict(), new AnotherConflict(), new SpecificConflict());
    }

    @ParameterizedTest
    @MethodSource("conflicts")
    void shouldGiveTheResultOfTheSecondAttemptAfterAnyOfItsConflicts(RuntimeException conflict) {
        assertThat(RetryOnce.on(failingWith(conflict), Conflict.class, AnotherConflict.class)).isEqualTo(2);
    }

    @Test
    void shouldNotRepeatAfterAnotherFailure() {
        Supplier<Integer> action = failingWith(new NoSuchElementException());

        assertThatThrownBy(() -> RetryOnce.on(action, Conflict.class)).isInstanceOf(NoSuchElementException.class);
        assertThat(attempts).hasValue(1);
    }

    @Test
    void shouldGiveUpAfterASecondConflict() {
        Supplier<Integer> action = failingWith(new Conflict(), new Conflict());

        assertThatThrownBy(() -> RetryOnce.on(action, Conflict.class)).isInstanceOf(Conflict.class);
        assertThat(attempts).hasValue(2);
    }

    @Test
    void shouldAlsoRepeatAnActionWithoutAResult() {
        Supplier<Integer> action = failingWith(new Conflict());
        Runnable withoutResult = action::get;

        RetryOnce.on(withoutResult, Conflict.class);

        assertThat(attempts).hasValue(2);
    }
}
