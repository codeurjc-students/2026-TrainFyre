package es.codeurjc.students.trainfyre.users.application.port.out;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.users.domain.IncidenceAlert;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

import java.util.Set;

/**
 * Emails riders about an incidence on the lines of their alerts.
 */
@SecondaryPort
public interface AlertMailPort {

    void sendIncidenceAlert(Set<EmailAddress> to, IncidenceAlert alert);
}
