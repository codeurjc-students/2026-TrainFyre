package es.codeurjc.students.trainfyre.ingest.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.net.URI;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MapDescriptionTest {

    private static final String NAME = "EMT Madrid";
    private static final ZoneId TIMEZONE = ZoneId.of("Europe/Madrid");
    private static final String COUNTRY = "ES";
    private static final URI WEBSITE = URI.create("https://www.emtmadrid.es");

    @Test
    void shouldKeepItsValuesWhenTheyAreValid() {
        MapDescription description = new MapDescription(NAME, TIMEZONE, COUNTRY, WEBSITE);

        assertThat(description.name()).isEqualTo(NAME);
        assertThat(description.timezone()).isEqualTo(TIMEZONE);
        assertThat(description.country()).isEqualTo(COUNTRY);
        assertThat(description.website()).isEqualTo(WEBSITE);
    }

    @Test
    void shouldAcceptAMapWithoutCountryNorWebsite() {
        MapDescription description = new MapDescription(NAME, TIMEZONE, null, null);

        assertThat(description.country()).isNull();
        assertThat(description.website()).isNull();
    }

    @Test
    void shouldStripTheName() {
        assertThat(new MapDescription("  " + NAME + "\t", TIMEZONE, COUNTRY, WEBSITE).name()).isEqualTo(NAME);
    }

    @Test
    void shouldNormalizeTheCountryToUppercase() {
        assertThat(new MapDescription(NAME, TIMEZONE, " es ", WEBSITE).country()).isEqualTo(COUNTRY);
    }

    @Test
    void shouldRejectNullName() {
        assertThatThrownBy(() -> new MapDescription(null, TIMEZONE, COUNTRY, WEBSITE))
                .isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest(name = "[{index}] name=''{0}''")
    @ValueSource(strings = {"", " ", "\t"})
    void shouldRejectEmptyOrBlankName(String name) {
        assertThatThrownBy(() -> new MapDescription(name, TIMEZONE, COUNTRY, WEBSITE))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectNullTimezone() {
        assertThatThrownBy(() -> new MapDescription(NAME, null, COUNTRY, WEBSITE))
                .isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest(name = "[{index}] country=''{0}''")
    @ValueSource(strings = {"", " ", "E", "ESP", "XX", "1A", "España"})
    void shouldRejectACountryThatIsNotAnIsoAlpha2Code(String country) {
        assertThatThrownBy(() -> new MapDescription(NAME, TIMEZONE, country, WEBSITE))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest(name = "[{index}] website=''{0}''")
    @ValueSource(strings = {"ftp://www.emtmadrid.es", "www.emtmadrid.es", "/relative/path", "mailto:info@emtmadrid.es", "https:///no-host"})
    void shouldRejectAWebsiteThatIsNotAnHttpUrlWithAHost(String website) {
        URI uri = URI.create(website);

        assertThatThrownBy(() -> new MapDescription(NAME, TIMEZONE, COUNTRY, uri))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest(name = "[{index}] website=''{0}''")
    @ValueSource(strings = {"http://www.emtmadrid.es", "HTTPS://www.emtmadrid.es/lines"})
    void shouldAcceptHttpAndHttpsWebsites(String website) {
        assertThat(new MapDescription(NAME, TIMEZONE, COUNTRY, URI.create(website)).website()).isEqualTo(URI.create(website));
    }
}
