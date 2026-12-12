package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.request;

/**
 * Limits of the requests of the network module. Identifiers appear in URL paths, so they cannot contain
 * {@code /} nor control characters, and their length matches the database columns.
 */
final class NetworkConstraints {

    static final String IDENTIFIER_PATTERN = "[^/\\p{Cntrl}]+";
    static final int IDENTIFIER_MAX_LENGTH = 255;
    static final int NAME_MAX_LENGTH = 255;
    static final int WEBSITE_MAX_LENGTH = 2048;
    static final String COLOR_PATTERN = "^#?[0-9A-Fa-f]{6}$";
    static final String COUNTRY_PATTERN = "^[A-Za-z]{2}$";
    static final int MAX_GEOMETRY_POINTS = 20_000;

    private NetworkConstraints() {
    }
}
