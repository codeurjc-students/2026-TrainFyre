package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.renfe;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Reads the JSON of a GTFS-Realtime alerts feed. Alerts without an id or without text are left out.
 */
class GtfsAlertsParser {

    private final ObjectMapper mapper = new ObjectMapper();

    /**
     * @throws IllegalArgumentException if the text is not a JSON feed
     */
    List<GtfsAlert> parse(String json) {
        JsonNode entities = readRoot(json).path("entity");
        if (entities.isMissingNode()) return List.of();
        if (!entities.isArray()) throw new IllegalArgumentException("the entity of the feed should be a list");

        List<GtfsAlert> alerts = new ArrayList<>();
        entities.forEach(entity -> toAlert(entity).ifPresent(alerts::add));

        return alerts;
    }

    private JsonNode readRoot(String json) {
        try {
            JsonNode root = mapper.readTree(json);
            if (root == null || !root.isObject()) throw new IllegalArgumentException("the feed should be a JSON object");
            return root;
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("the feed is not valid JSON", e);
        }
    }

    private Optional<GtfsAlert> toAlert(JsonNode entity) {
        JsonNode alert = entity.path("alert");
        String id = entity.path("id").asText("");
        String text = alert.path("descriptionText").path("translation").path(0).path("text").asText("");

        if (id.isBlank() || text.isBlank()) return Optional.empty();

        List<String> routeIds = new ArrayList<>();
        alert.path("informedEntity").forEach(informed -> {
            String routeId = informed.path("routeId").asText("");
            if (!routeId.isBlank()) routeIds.add(routeId);
        });

        return Optional.of(new GtfsAlert(id, startOf(alert), text, List.copyOf(routeIds)));
    }

    private static Instant startOf(JsonNode alert) {
        String start = alert.path("activePeriod").path(0).path("start").asText("");

        return start.isBlank() ? null : Instant.ofEpochSecond(Long.parseLong(start));
    }
}
