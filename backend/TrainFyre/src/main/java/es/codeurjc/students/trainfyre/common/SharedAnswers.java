package es.codeurjc.students.trainfyre.common;

import java.time.Duration;
import java.time.Instant;
import java.util.function.Supplier;

public final class SharedAnswers<K, V> {

    public SharedAnswers(Duration maxAge, int maxQuestions) {
    }

    public V get(K question, Instant now, Supplier<V> reader) {
        return reader.get();
    }
}
