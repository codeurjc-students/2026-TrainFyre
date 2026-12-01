package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.network.domain.DataSource;
import es.codeurjc.students.trainfyre.network.domain.MapMetadata;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.net.URI;
import java.time.ZoneId;

/**
 * Metadata of a map as it travels in a request, both to create a map and, as the whole body, to replace its
 * metadata. The shape is checked here; that the timezone, country and website mean something is left to the
 * domain.
 */
public record MapMetadataRequest(
        @NotBlank
        @Size(max = NetworkConstraints.IDENTIFIER_MAX_LENGTH)
        @Pattern(regexp = NetworkConstraints.IDENTIFIER_PATTERN)
        String provider,

        @NotBlank
        @Size(max = NetworkConstraints.IDENTIFIER_MAX_LENGTH)
        @Pattern(regexp = NetworkConstraints.IDENTIFIER_PATTERN)
        String externalId,

        @NotBlank
        @Size(max = NetworkConstraints.NAME_MAX_LENGTH)
        String name,

        @NotBlank
        String timezone,

        @Pattern(regexp = NetworkConstraints.COUNTRY_PATTERN)
        String country,

        @Size(max = NetworkConstraints.WEBSITE_MAX_LENGTH)
        String website
) {

    /**
     * @throws java.time.DateTimeException if the timezone is not a known zone
     * @throws IllegalArgumentException if the website is not a valid http or https URL, or the country is not
     *         an ISO 3166-1 alpha-2 code
     */
    public MapMetadata toDomain() {
        return new MapMetadata(
                new DataSource(provider, externalId),
                name,
                ZoneId.of(timezone),
                country,
                website != null ? URI.create(website) : null
        );
    }
}
