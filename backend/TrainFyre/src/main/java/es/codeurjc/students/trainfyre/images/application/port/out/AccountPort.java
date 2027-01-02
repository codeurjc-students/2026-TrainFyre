package es.codeurjc.students.trainfyre.images.application.port.out;

import org.jmolecules.architecture.hexagonal.SecondaryPort;

import java.util.UUID;

@SecondaryPort
public interface AccountPort {

    boolean exists(UUID accountId);
}
