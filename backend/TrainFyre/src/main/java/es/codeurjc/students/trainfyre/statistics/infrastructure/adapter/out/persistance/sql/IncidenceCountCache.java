package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.CachedCount;
import org.springframework.stereotype.Component;

/**
 * Keeps the total number of incidences so that reading a page does not count them every time. The adapter
 * invalidates it on every write.
 */
@Component
public class IncidenceCountCache {

    private final CachedCount count;

    public IncidenceCountCache(SpringDataIncidenceRepository repository) {
        this.count = new CachedCount(repository::count);
    }

    public long getTotalElements() {
        return count.get();
    }

    public void invalidate() {
        count.invalidate();
    }
}
