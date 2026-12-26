package es.codeurjc.students.trainfyre.security.domain;

import org.jmolecules.architecture.hexagonal.SecondaryPort;

import java.time.Instant;

@SecondaryPort
public interface AccessTokenIssuer {

    /** A token for {@code user}, whose session began when it signed in, at {@code signedInAt}. */
    AccessToken issue(AuthenticatedUser user, Instant signedInAt);
}
