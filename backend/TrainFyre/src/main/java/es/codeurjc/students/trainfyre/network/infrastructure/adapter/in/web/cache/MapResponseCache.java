package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.cache;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import es.codeurjc.students.trainfyre.network.domain.event.TransportMapRemoved;
import es.codeurjc.students.trainfyre.network.domain.event.TransportMapSynchronized;
import org.springframework.context.event.EventListener;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;

/**
 * Keeps in memory the last responses of the public map endpoints. There are few maps, they change rarely and every
 * rider reads them, but building one takes reading all its lines and their geometry.
 * <p>
 * A map has two addresses, its id and its source, and the catalogue shows its data too, so a change of a map makes
 * all of them be forgotten. Changes arrive as writes to the API or as the announcements of the module, which also
 * tell the two addresses of each map when the application starts. Entries last {@link #MAX_AGE} at most.
 */
public class MapResponseCache {

    static final String MAPS_PATH = "/api/v2/maps";

    private static final String SOURCES_PATH = MAPS_PATH + "/sources/";
    private static final Duration MAX_AGE = Duration.ofMinutes(10);
    private static final long MAX_BYTES = 32L * 1024 * 1024;

    private final Cache<String, CachedResponse> responses = Caffeine.newBuilder()
            .expireAfterWrite(MAX_AGE)
            .maximumWeight(MAX_BYTES)
            .weigher((String address, CachedResponse response) -> address.length() + response.size())
            .build();

    /** The other address of each map: from its id to its source and from its source to its id. */
    private final Map<String, String> otherAddresses = new ConcurrentHashMap<>();
    private final AtomicLong changes = new AtomicLong();

    /**
     * The response kept for the address, or the one of {@code reader}, which is kept unless a map changed while it was
     * being read. Simultaneous readers of the same address wait for the first one instead of repeating its work.
     *
     * @param address the decoded path with its query string
     * @param reader builds the response, or gives {@code null} if it must not be kept
     */
    Optional<CachedResponse> get(String address, Supplier<CachedResponse> reader) {
        throw new UnsupportedOperationException();
    }

    /** Forgets what a write to {@code path} may have changed. */
    void forgetWrittenAt(String path) {
        throw new UnsupportedOperationException();
    }

    @EventListener
    public void onMapSynchronized(TransportMapSynchronized event) {
        // Red phase: not implemented yet.
    }

    @EventListener
    public void onMapRemoved(TransportMapRemoved event) {
        // Red phase: not implemented yet.
    }
}
