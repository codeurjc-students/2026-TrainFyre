package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.cache;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import es.codeurjc.students.trainfyre.network.domain.event.TransportMapRemoved;
import es.codeurjc.students.trainfyre.network.domain.event.TransportMapSynchronized;
import org.springframework.context.event.EventListener;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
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

    /** The route of the controllers, which is part of the API and not a setting. */
    @SuppressWarnings("java:S1075")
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
     * @param address the decoded path, with the parameters that change its answer
     * @param reader builds the response, or gives {@code null} if it must not be kept
     */
    Optional<CachedResponse> get(String address, Supplier<CachedResponse> reader) {
        return Optional.ofNullable(responses.get(address, missing -> {
            long changesBefore = changes.get();
            CachedResponse response = reader.get();
            return changes.get() == changesBefore ? response : null;
        }));
    }

    /** Forgets what a write to {@code path} may have changed. */
    void forgetWrittenAt(String path) {
        forget(mapAddressOf(path));
    }

    @EventListener
    public void onMapSynchronized(TransportMapSynchronized event) {
        String byId = addressOf(event.mapId());
        String bySource = SOURCES_PATH + event.provider() + "/" + event.externalId();

        afterCommit(() -> {
            String previousSource = otherAddresses.put(byId, bySource);
            if (previousSource != null && !previousSource.equals(bySource)) {
                otherAddresses.remove(previousSource);
                forget(previousSource);
            }
            otherAddresses.put(bySource, byId);
            forget(byId);
        });
    }

    @EventListener
    public void onMapRemoved(TransportMapRemoved event) {
        String byId = addressOf(event.mapId());

        afterCommit(() -> {
            forget(byId);
            String bySource = otherAddresses.remove(byId);
            if (bySource != null) otherAddresses.remove(bySource);
        });
    }

    /** Before the commit another request could read the old map and keep it again. */
    private static void afterCommit(Runnable action) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            action.run();
            return;
        }

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                action.run();
            }
        });
    }

    private void forget(String mapAddress) {
        String otherAddress = otherAddresses.get(mapAddress);

        changes.incrementAndGet();
        responses.asMap().keySet().removeIf(address ->
                isInside(address, mapAddress) || isCatalogue(address) || otherAddress != null && isInside(address, otherAddress));
    }

    private static boolean isInside(String address, String mapAddress) {
        return !isCatalogue(mapAddress)
                && address.startsWith(mapAddress)
                && (address.length() == mapAddress.length() || "/?".indexOf(address.charAt(mapAddress.length())) >= 0);
    }

    private static boolean isCatalogue(String address) {
        return address.equals(MAPS_PATH) || address.startsWith(MAPS_PATH + "?");
    }

    private static String addressOf(UUID mapId) {
        return MAPS_PATH + "/" + mapId;
    }

    /** The address of the map a path belongs to: one segment after the maps, or three if it is a source. */
    private static String mapAddressOf(String path) {
        int segments = path.startsWith(SOURCES_PATH) ? 3 : 1;
        int end = MAPS_PATH.length();
        for (int segment = 0; segment < segments && end >= 0 && end < path.length(); segment++) {
            int next = path.indexOf('/', end + 1);
            end = next < 0 ? path.length() : next;
        }

        return path.substring(0, end);
    }
}
