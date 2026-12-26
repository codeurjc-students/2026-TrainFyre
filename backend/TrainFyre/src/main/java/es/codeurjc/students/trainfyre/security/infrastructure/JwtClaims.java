package es.codeurjc.students.trainfyre.security.infrastructure;

public final class JwtClaims {

    public static final String ROLES = "roles";
    /** When the user signed in, in seconds; the name is the one of OpenID Connect. */
    public static final String SIGNED_IN_AT = "auth_time";

    private JwtClaims() {
    }
}
