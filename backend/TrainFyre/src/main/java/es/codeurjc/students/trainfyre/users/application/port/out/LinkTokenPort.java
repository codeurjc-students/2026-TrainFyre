package es.codeurjc.students.trainfyre.users.application.port.out;

import org.jmolecules.architecture.hexagonal.SecondaryPort;

/**
 * Makes the secret tokens of the links sent by email: unpredictable and safe to put in a URL as they are.
 */
@SecondaryPort
public interface LinkTokenPort {

    String newToken();
}
