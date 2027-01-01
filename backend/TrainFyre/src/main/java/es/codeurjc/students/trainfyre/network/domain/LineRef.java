package es.codeurjc.students.trainfyre.network.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.util.Objects;

/**
 * Way to identify an existing line of a {@link TransportMap}: by its {@link LineId} or by its external id.
 */
@ValueObject
public sealed interface LineRef {

    @ValueObject
    record ById(LineId id) implements LineRef {

        public ById {
            Objects.requireNonNull(id, "id should not be null");
        }
    }

    /** The external id is stripped, but it is case sensitive. */
    @ValueObject
    record ByExternalId(String externalId) implements LineRef {

        public ByExternalId {
            externalId = Line.normalizeExternalId(externalId);
        }
    }
}
