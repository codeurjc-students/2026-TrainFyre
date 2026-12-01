package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.response;

import java.util.UUID;

/**
 * The identifier of a user that has just been created.
 */
public record UserCreatedResponse(UUID id) {
}
