package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.network.domain.Line;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/**
 * The lines of a map that have a geometry, as a GeoJSON {@code FeatureCollection}. The lines without geometry are
 * not in it, so a client that wants to know which ones are missing compares it with the lines of the map. They are
 * sorted like the lines of the map, so the response does not depend on how they are stored.
 */
public record LineFeatureCollectionResponse(String type, List<LineFeatureResponse> features) {

    static final String FEATURE_COLLECTION = "FeatureCollection";

    private static final Comparator<LineFeatureResponse> BY_NAME_THEN_EXTERNAL_ID =
            Comparator.comparing((LineFeatureResponse feature) -> feature.properties().shortName(), NaturalOrder.COMPARATOR)
                    .thenComparing(feature -> feature.properties().externalId(), NaturalOrder.COMPARATOR);

    public static LineFeatureCollectionResponse from(Collection<Line> lines) {
        List<LineFeatureResponse> features = lines.stream()
                .filter(line -> line.getGeometry() != null)
                .map(LineFeatureResponse::from)
                .sorted(BY_NAME_THEN_EXTERNAL_ID)
                .toList();

        return new LineFeatureCollectionResponse(FEATURE_COLLECTION, features);
    }
}
