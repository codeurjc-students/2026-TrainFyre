package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.network.domain.Line;

import java.util.Collection;
import java.util.List;

public record LineFeatureCollectionResponse(String type, List<LineFeatureResponse> features) {

    public static LineFeatureCollectionResponse from(Collection<Line> lines) {
        throw new UnsupportedOperationException();
    }
}
