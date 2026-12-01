package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.network.domain.LineName;

public record LineNameRequest(String shortName, String longName) {

    public LineName toDomain() {
        throw new UnsupportedOperationException();
    }
}
