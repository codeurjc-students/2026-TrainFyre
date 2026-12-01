package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web;

import es.codeurjc.students.trainfyre.network.application.port.in.ref.LineRef;
import es.codeurjc.students.trainfyre.network.application.port.in.ref.MapRef;
import es.codeurjc.students.trainfyre.network.domain.DataSource;
import es.codeurjc.students.trainfyre.network.domain.LineId;

import java.util.UUID;

/**
 * Builds the references that identify a map or a line from the path variables of a request. Each resource can
 * be addressed in two ways, by its id or by its external identifiers, and exactly one of them is present.
 */
final class WebRefs {

    private WebRefs() {
    }

    /**
     * @throws IllegalArgumentException if the provider or the external id is blank
     */
    static MapRef map(UUID mapId, String provider, String externalId) {
        return mapId != null
                ? new MapRef.ById(mapId)
                : new MapRef.BySource(new DataSource(provider, externalId));
    }

    /**
     * @throws IllegalArgumentException if the external id is blank
     */
    static LineRef line(Long lineId, String externalId) {
        return lineId != null
                ? new LineRef.ById(new LineId(lineId))
                : new LineRef.ByExternalId(externalId);
    }
}
