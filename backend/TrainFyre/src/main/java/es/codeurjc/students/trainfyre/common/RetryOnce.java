package es.codeurjc.students.trainfyre.common;

import java.util.function.Supplier;

/**
 * Repeats a change once when somebody else saved the same thing at the same time. The action has to read again what it changes,
 * so the second time it is applied on top of what the other one saved. A second conflict is not caught.
 */
public final class RetryOnce {

    private RetryOnce() {
    }

    @SafeVarargs
    public static <T> T on(Supplier<T> action, Class<? extends RuntimeException>... conflicts) {
        throw new UnsupportedOperationException();
    }

    @SafeVarargs
    public static void on(Runnable action, Class<? extends RuntimeException>... conflicts) {
        throw new UnsupportedOperationException();
    }
}
