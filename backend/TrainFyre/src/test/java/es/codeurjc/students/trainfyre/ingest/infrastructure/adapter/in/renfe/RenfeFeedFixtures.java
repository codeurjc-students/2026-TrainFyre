package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.renfe;

import java.util.Arrays;
import java.util.stream.Collectors;

/** Builds the JSON of an alerts feed like the one Renfe publishes. */
final class RenfeFeedFixtures {

    static final String EMPTY_FEED = "{\"header\":{\"gtfsRealtimeVersion\":\"2.0\"},\"entity\":[]}";

    private RenfeFeedFixtures() {
    }

    static String feed(String... alerts) {
        return "{\"header\":{\"gtfsRealtimeVersion\":\"2.0\",\"timestamp\":\"1796383806\"},\"entity\":["
                + String.join(",", alerts) + "]}";
    }

    /** An alert that informs about the given routes and began at the given epoch second. */
    static String alert(String id, long startEpochSeconds, String text, String... routeIds) {
        String entities = Arrays.stream(routeIds)
                .map(routeId -> "{\"routeId\":\"" + routeId + "\"}")
                .collect(Collectors.joining(","));

        return "{\"id\":\"" + id + "\",\"alert\":{\"activePeriod\":[{\"start\":\"" + startEpochSeconds + "\"}],"
                + "\"informedEntity\":[" + entities + "],"
                + "\"descriptionText\":{\"translation\":[{\"text\":\"" + text + "\",\"language\":\"es\"}]}}}";
    }

    /** An alert that informs about a stop and no route. */
    static String stopAlert(String id, long startEpochSeconds, String text, String stopId) {
        return "{\"id\":\"" + id + "\",\"alert\":{\"activePeriod\":[{\"start\":\"" + startEpochSeconds + "\"}],"
                + "\"informedEntity\":[{\"stopId\":\"" + stopId + "\"}],"
                + "\"descriptionText\":{\"translation\":[{\"text\":\"" + text + "\",\"language\":\"es\"}]}}}";
    }
}
