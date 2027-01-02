package es.codeurjc.students.trainfyre.common;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;

import java.time.Duration;
import java.time.Instant;
import java.util.function.Supplier;

/**
 * Remembers for a while what was read, so the ones who ask the same share one reading. The ones who ask while it is
 * being read wait for it instead of repeating it.
 *
 * @param <K> what identifies a question: two equal ones have the same answer
 * @param <V> the answer, which is shared, so nobody may change it
 */
public final class SharedAnswers<K, V> {

    private final Duration maxAge;
    private final Cache<K, Answer<V>> answers;

    /**
     * @param maxAge how old an answer can be
     * @param maxQuestions how many are remembered, so asking many different things does not fill the memory
     */
    public SharedAnswers(Duration maxAge, int maxQuestions) {
        this.maxAge = maxAge;
        this.answers = Caffeine.newBuilder().maximumSize(maxQuestions).expireAfterWrite(maxAge).build();
    }

    /** The answer that is remembered or, if it is missing or too old at {@code now}, the one of {@code reader}. */
    public V get(K question, Instant now, Supplier<V> reader) {
        return answers.asMap().compute(question, (_, last) ->
                last != null && now.isBefore(last.readAt().plus(maxAge)) ? last : new Answer<>(reader.get(), now)).value();
    }

    private record Answer<V>(V value, Instant readAt) {
    }
}
