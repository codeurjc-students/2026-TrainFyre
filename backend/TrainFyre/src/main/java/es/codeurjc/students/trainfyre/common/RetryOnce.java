package es.codeurjc.students.trainfyre.common;

import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * Repeats a change once when somebody else saved the same thing at the same time. The action has to read again what it changes,
 * so the second time it is applied on top of what the other one saved. A second conflict is not caught.
 */
public final class RetryOnce {

    private RetryOnce() {
    }

    @SafeVarargs
    public static <T> T on(Supplier<T> action, Class<? extends RuntimeException>... conflicts) {
        try {
            return action.get();
        } catch (RuntimeException failure) {
            if (Stream.of(conflicts).noneMatch(conflict -> conflict.isInstance(failure))) throw failure;
            return action.get();
        }
    }

    @SafeVarargs
    public static void on(Runnable action, Class<? extends RuntimeException>... conflicts) {
        on(() -> {
            action.run();
            return null;
        }, conflicts);
    }
}
