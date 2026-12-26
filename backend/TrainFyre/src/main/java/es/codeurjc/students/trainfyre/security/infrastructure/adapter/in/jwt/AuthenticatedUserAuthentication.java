package es.codeurjc.students.trainfyre.security.infrastructure.adapter.in.jwt;

import es.codeurjc.students.trainfyre.security.domain.AuthenticatedUser;
import es.codeurjc.students.trainfyre.security.infrastructure.JwtClaims;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;

public class AuthenticatedUserAuthentication extends AbstractAuthenticationToken {

    private final AuthenticatedUser principal;
    private final Jwt credentials;

    public AuthenticatedUserAuthentication(AuthenticatedUser principal, Jwt credentials) {
        super(principal.roles().stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role.name()))
                .toList());
        this.principal = principal;
        this.credentials = credentials;
        setAuthenticated(true);
    }

    @Override
    public AuthenticatedUser getPrincipal() {
        return principal;
    }

    @Override
    public Jwt getCredentials() {
        return credentials;
    }

    /** When the session of this token began, by signing in; renewing it does not change it. */
    public Instant getSignedInAt() {
        return credentials.getClaimAsInstant(JwtClaims.SIGNED_IN_AT);
    }

    @Override
    public String getName() {
        return principal.id().toString();
    }
}
