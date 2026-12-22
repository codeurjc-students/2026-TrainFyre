package es.codeurjc.students.trainfyre.users.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;

import java.util.UUID;

/** Forgets the copy of a map that no longer exists in the network module. */
public interface RemoveAlertMapUseCase extends UseCase<UUID, Void> {
}
