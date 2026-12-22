package es.codeurjc.students.trainfyre.users.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;
import es.codeurjc.students.trainfyre.users.domain.AlertMap;

/** Keeps the copy of a map of the network module up to date. */
public interface SynchronizeAlertMapUseCase extends UseCase<AlertMap, Void> {
}
