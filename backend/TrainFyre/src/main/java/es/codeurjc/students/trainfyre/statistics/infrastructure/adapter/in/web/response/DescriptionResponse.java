package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.statistics.domain.Description;

public record DescriptionResponse(String name, String summary) {

    public static DescriptionResponse from(Description description) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
