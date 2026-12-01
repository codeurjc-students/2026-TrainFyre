package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.network.domain.LineName;
import jakarta.validation.constraints.Size;

/**
 * Name of a line as it travels in a request. At least one of the two names must be given: when only one is,
 * the other takes its value. It is always sent whole, so an update replaces both names.
 */
public record LineNameRequest(
        @Size(max = NetworkConstraints.NAME_MAX_LENGTH)
        String shortName,

        @Size(max = NetworkConstraints.NAME_MAX_LENGTH)
        String longName
) {

    /**
     * @throws IllegalArgumentException if neither name is given
     */
    public LineName toDomain() {
        return new LineName(shortName, longName);
    }
}
