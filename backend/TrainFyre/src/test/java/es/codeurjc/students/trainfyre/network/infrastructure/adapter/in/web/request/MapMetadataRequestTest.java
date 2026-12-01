package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.network.domain.DataSource;
import es.codeurjc.students.trainfyre.network.domain.MapMetadata;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.net.URI;
import java.time.DateTimeException;
import java.time.ZoneId;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.request.NetworkConstraints.IDENTIFIER_MAX_LENGTH;
import static es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.request.NetworkConstraints.NAME_MAX_LENGTH;
import static es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.request.NetworkConstraints.WEBSITE_MAX_LENGTH;
import static es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.request.RequestValidation.violatedPaths;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MapMetadataRequestTest {

    private static final String PROVIDER = "renfe";
    private static final String EXTERNAL_ID = "cercanias-madrid";
    private static final String NAME = "Cercanías Madrid";
    private static final String TIMEZONE = "Europe/Madrid";
    private static final String COUNTRY = "ES";
    private static final String WEBSITE = "https://www.renfe.com";

    private static MapMetadataRequest valid() {
        return new MapMetadataRequest(PROVIDER, EXTERNAL_ID, NAME, TIMEZONE, COUNTRY, WEBSITE);
    }

    @Test
    void shouldBuildMetadataWithAllTheData() {
        MapMetadata metadata = valid().toDomain();

        assertThat(metadata).isEqualTo(new MapMetadata(new DataSource(PROVIDER, EXTERNAL_ID), NAME,
                ZoneId.of(TIMEZONE), COUNTRY, URI.create(WEBSITE)));
    }

    @Test
    void shouldBuildMetadataWithoutCountryAndWebsiteWhenTheyAreMissing() {
        MapMetadata metadata = new MapMetadataRequest(PROVIDER, EXTERNAL_ID, NAME, TIMEZONE, null, null).toDomain();

        assertThat(metadata.country()).isNull();
        assertThat(metadata.website()).isNull();
    }

    @Test
    void shouldThrowDateTimeExceptionWhenTimezoneIsNotAKnownZone() {
        MapMetadataRequest request = new MapMetadataRequest(PROVIDER, EXTERNAL_ID, NAME, "Mars/Olympus", null, null);

        assertThatThrownBy(request::toDomain).isInstanceOf(DateTimeException.class);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("dataRejectedByTheDomain")
    void shouldThrowIllegalArgumentExceptionWhenTheDomainRejectsTheData(String scenario, String country, String website) {
        MapMetadataRequest request = new MapMetadataRequest(PROVIDER, EXTERNAL_ID, NAME, TIMEZONE, country, website);

        assertThatThrownBy(request::toDomain).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldAcceptRequestWithAllTheData() {
        assertThat(violatedPaths(valid())).isEmpty();
    }

    @Test
    void shouldAcceptRequestWithoutCountryAndWebsite() {
        assertThat(violatedPaths(new MapMetadataRequest(PROVIDER, EXTERNAL_ID, NAME, TIMEZONE, null, null))).isEmpty();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "a/b", "a\tb"})
    void shouldRejectProviderAndExternalIdThatAreBlankOrHaveSlashesOrControlCharacters(String invalid) {
        assertThat(violatedPaths(new MapMetadataRequest(invalid, EXTERNAL_ID, NAME, TIMEZONE, null, null)))
                .containsExactly("provider");
        assertThat(violatedPaths(new MapMetadataRequest(PROVIDER, invalid, NAME, TIMEZONE, null, null)))
                .containsExactly("externalId");
    }

    @Test
    void shouldRejectProviderAndExternalIdLongerThanTheColumn() {
        String tooLong = "a".repeat(IDENTIFIER_MAX_LENGTH + 1);

        assertThat(violatedPaths(new MapMetadataRequest(tooLong, tooLong, NAME, TIMEZONE, null, null)))
                .containsExactlyInAnyOrder("provider", "externalId");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" "})
    void shouldRejectBlankNameAndTimezone(String blank) {
        assertThat(violatedPaths(new MapMetadataRequest(PROVIDER, EXTERNAL_ID, blank, blank, null, null)))
                .containsExactlyInAnyOrder("name", "timezone");
    }

    @Test
    void shouldRejectNameLongerThanTheColumn() {
        String tooLong = "a".repeat(NAME_MAX_LENGTH + 1);

        assertThat(violatedPaths(new MapMetadataRequest(PROVIDER, EXTERNAL_ID, tooLong, TIMEZONE, null, null)))
                .containsExactly("name");
    }

    @ParameterizedTest
    @ValueSource(strings = {"es", "ES", "Fr"})
    void shouldAcceptTwoLetterCountries(String country) {
        assertThat(violatedPaths(new MapMetadataRequest(PROVIDER, EXTERNAL_ID, NAME, TIMEZONE, country, null)))
                .isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "E", "ESP", "E1", "1A"})
    void shouldRejectCountriesThatAreNotTwoLetters(String country) {
        assertThat(violatedPaths(new MapMetadataRequest(PROVIDER, EXTERNAL_ID, NAME, TIMEZONE, country, null)))
                .containsExactly("country");
    }

    @Test
    void shouldRejectWebsiteLongerThanTheColumn() {
        String tooLong = "https://example.com/" + "a".repeat(WEBSITE_MAX_LENGTH);

        assertThat(violatedPaths(new MapMetadataRequest(PROVIDER, EXTERNAL_ID, NAME, TIMEZONE, null, tooLong)))
                .containsExactly("website");
    }

    private static Stream<Arguments> dataRejectedByTheDomain() {
        return Stream.of(
                Arguments.of("country that is not an ISO code", "ZZ", null),
                Arguments.of("website without scheme", null, "www.renfe.com"),
                Arguments.of("website that is not http", null, "ftp://renfe.com"),
                Arguments.of("website that is not a valid uri", null, "not a uri")
        );
    }
}
