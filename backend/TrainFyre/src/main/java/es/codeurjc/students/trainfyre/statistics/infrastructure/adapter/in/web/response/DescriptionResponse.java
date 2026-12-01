package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.statistics.domain.Description;

public record DescriptionResponse(String name, String summary) {

    public static DescriptionResponse from(Description description) {
        return new DescriptionResponse(description.name(), description.summary());
    }
}
