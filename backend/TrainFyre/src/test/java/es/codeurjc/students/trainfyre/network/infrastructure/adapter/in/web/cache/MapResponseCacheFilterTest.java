package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.cache;

import es.codeurjc.students.trainfyre.network.domain.event.TransportMapRemoved;
import es.codeurjc.students.trainfyre.network.domain.event.TransportMapSynchronized;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import java.util.zip.GZIPInputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MapResponseCacheFilterTest {

    private static final UUID MAP_ID = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
    private static final UUID OTHER_ID = UUID.fromString("223e4567-e89b-12d3-a456-426614174000");
    private static final String MAPS = "/api/v2/maps";
    private static final String MAP = MAPS + "/" + MAP_ID;
    private static final String MAP_BY_SOURCE = MAPS + "/sources/renfe/10";
    private static final String OTHER_MAP = MAPS + "/" + OTHER_ID;

    private final MapResponseCache cache = new MapResponseCache();
    private final MapResponseCacheFilter filter = new MapResponseCacheFilter(cache);
    private int served;

    /** Answers like the controllers: each time a different body, so a repeated one can only come from the cache. */
    private final FilterChain controllers = (request, response) -> {
        response.setContentType("application/geo+json");
        response.getOutputStream().write(("cañada " + ++served).getBytes(StandardCharsets.UTF_8));
    };

    @BeforeEach
    void announceTheMaps() {
        cache.onMapSynchronized(announcementOf(MAP_ID, "renfe", "10"));
        cache.onMapSynchronized(announcementOf(OTHER_ID, "metro-madrid", "madrid"));
    }

    @AfterEach
    void endTransaction() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) TransactionSynchronizationManager.clearSynchronization();
    }

    @Test
    void shouldAnswerARepeatedReadWithTheSameResponseWithoutReachingTheControllers() throws Exception {
        MockHttpServletResponse first = get(MAP);
        MockHttpServletResponse second = get(MAP);

        assertThat(served).isEqualTo(1);
        assertThat(second.getStatus()).isEqualTo(200);
        assertThat(second.getContentType()).isEqualTo("application/geo+json");
        assertThat(second.getContentAsByteArray()).isEqualTo(first.getContentAsByteArray());
        assertThat(second.getContentAsString(StandardCharsets.UTF_8)).isEqualTo("cañada 1");
    }

    @ParameterizedTest(name = "{0}={1}")
    @CsvSource({"page, 1", "size, 50", "lineId, 7"})
    void shouldKeepEachPageOfTheCatalogueApart(String parameter, String value) throws Exception {
        get(MAPS);

        assertThat(bodyOf(read(MAPS, parameter, value))).isEqualTo("cañada 2");
        assertThat(bodyOf(read(MAPS, parameter, value))).isEqualTo("cañada 2");
        assertThat(bodyOf(get(MAPS))).isEqualTo("cañada 1");
    }

    @Test
    void shouldKeepTheMapsOfEachGroupOfLinesApart() throws Exception {
        assertThat(bodyOf(read(MAPS, "lineId", "1", "2"))).isEqualTo("cañada 1");
        assertThat(bodyOf(read(MAPS, "lineId", "1", "3"))).isEqualTo("cañada 2");
    }

    @ParameterizedTest
    @ValueSource(strings = {MAPS, MAP_BY_SOURCE, MAP_BY_SOURCE + "/geometry"})
    void shouldAnswerFromTheCacheWhenTheRequestHasAParameterThatChangesNothing(String path) throws Exception {
        get(path);

        assertThat(bodyOf(read(path, "x", "1"))).isEqualTo("cañada 1");
        assertThat(served).isEqualTo(1);
    }

    @Test
    void shouldSendTheBodyCompressedOnlyToWhoAcceptsGzip() throws Exception {
        MockHttpServletRequest compressed = request("GET", MAP);
        compressed.addHeader(HttpHeaders.ACCEPT_ENCODING, "gzip, deflate, br");

        MockHttpServletResponse response = send(compressed, controllers);

        assertThat(response.getHeader(HttpHeaders.CONTENT_ENCODING)).isEqualTo("gzip");
        assertThat(unzip(response.getContentAsByteArray())).isEqualTo("cañada 1");
        assertThat(get(MAP).getHeader(HttpHeaders.CONTENT_ENCODING)).isNull();
        assertThat(response.getHeaders(HttpHeaders.VARY)).contains(HttpHeaders.ACCEPT_ENCODING);
    }

    @Test
    void shouldAnswerNotModifiedWhenTheBrowserAlreadyHasTheCurrentVersion() throws Exception {
        MockHttpServletResponse first = get(MAP);
        MockHttpServletRequest revalidation = request("GET", MAP);
        revalidation.addHeader(HttpHeaders.IF_NONE_MATCH, first.getHeader(HttpHeaders.ETAG));

        MockHttpServletResponse response = send(revalidation, controllers);

        assertThat(first.getHeader(HttpHeaders.CACHE_CONTROL)).isEqualTo("no-cache");
        assertThat(response.getStatus()).isEqualTo(304);
        assertThat(response.getContentAsByteArray()).isEmpty();
    }

    @ParameterizedTest(name = "{0} on {1}")
    @CsvSource({
            "PUT, /api/v2/maps/123e4567-e89b-12d3-a456-426614174000/bounds",
            "PATCH, /api/v2/maps/123E4567-E89B-12D3-A456-426614174000/lines/external/C1",
            "DELETE, /api/v2/maps/sources/renfe/10",
            "PUT, /api/v2/maps/sources/%72enfe/10"
    })
    void shouldForgetTheMapUnderItsTwoAddressesAndTheCatalogueWhenItIsWritten(String method, String path) throws Exception {
        readEverything();

        send(request(method, path), (request, response) -> { });

        assertThat(isCached(MAP)).isFalse();
        assertThat(isCached(MAP_BY_SOURCE + "/geometry")).isFalse();
        assertThat(isCached(MAPS)).isFalse();
        assertThat(isCached(OTHER_MAP)).isTrue();
    }

    @Test
    void shouldForgetOnlyTheCatalogueWhenAMapIsCreated() throws Exception {
        readEverything();

        send(request("POST", MAPS), (request, response) -> { });

        assertThat(isCached(MAPS)).isFalse();
        assertThat(isCached(MAP)).isTrue();
    }

    @Test
    void shouldForgetTheMapWhenTheRestOfTheSystemAnnouncesItsChangeOrRemoval() throws Exception {
        readEverything();
        cache.onMapSynchronized(announcementOf(MAP_ID, "renfe", "10"));
        assertThat(isCached(MAP_BY_SOURCE + "/geometry")).isFalse();

        readEverything();
        cache.onMapRemoved(new TransportMapRemoved(MAP_ID));
        assertThat(isCached(MAP_BY_SOURCE + "/geometry")).isFalse();
        assertThat(isCached(OTHER_MAP)).isTrue();
    }

    @Test
    void shouldWaitForTheCommitWhenTheChangeIsAnnouncedInsideATransaction() throws Exception {
        readEverything();
        TransactionSynchronizationManager.initSynchronization();

        cache.onMapSynchronized(announcementOf(MAP_ID, "renfe", "10"));

        assertThat(isCached(MAP)).isTrue();
        TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);
        assertThat(isCached(MAP)).isFalse();
    }

    @Test
    void shouldNotKeepAResponseReadWhileTheMapWasChanging() throws Exception {
        MockHttpServletResponse stale = send(request("GET", MAP), (request, response) -> {
            controllers.doFilter(request, response);
            cache.onMapSynchronized(announcementOf(MAP_ID, "renfe", "10"));
        });

        assertThat(stale.getContentAsString(StandardCharsets.UTF_8)).isEqualTo("cañada 1");
        assertThat(isCached(MAP)).isFalse();
    }

    @ParameterizedTest
    @ValueSource(ints = {400, 404, 500})
    void shouldPassErrorsThroughWithoutKeepingThem(int status) throws Exception {
        FilterChain failing = (request, response) -> {
            ((HttpServletResponse) response).setStatus(status);
            response.getOutputStream().write("problem".getBytes(StandardCharsets.UTF_8));
        };

        MockHttpServletResponse response = send(request("GET", MAP), failing);

        assertThat(response.getStatus()).isEqualTo(status);
        assertThat(response.getContentAsString()).isEqualTo("problem");
        assertThat(isCached(MAP)).isFalse();
    }

    @Test
    void shouldLetTheFailuresOfTheRequestThrough() {
        assertThatThrownBy(() -> send(request("GET", MAP), (request, response) -> { throw new IOException("io"); }))
                .isInstanceOf(IOException.class).hasMessage("io");
        assertThatThrownBy(() -> send(request("GET", MAP), (request, response) -> { throw new ServletException("servlet"); }))
                .isInstanceOf(ServletException.class).hasMessage("servlet");
    }

    private void readEverything() throws Exception {
        for (String path : List.of(MAPS, MAP, MAP_BY_SOURCE + "/geometry", OTHER_MAP)) get(path);
    }

    private boolean isCached(String path) throws Exception {
        int before = served;
        get(path);
        return served == before;
    }

    /** With a parameter in its query, as a server receives it. */
    private MockHttpServletResponse read(String path, String parameter, String... values) throws Exception {
        MockHttpServletRequest request = request("GET", path);
        request.setParameter(parameter, values);
        request.setQueryString(parameter + "=" + String.join("&" + parameter + "=", values));

        return send(request, controllers);
    }

    private static String bodyOf(MockHttpServletResponse response) {
        return new String(response.getContentAsByteArray(), StandardCharsets.UTF_8);
    }

    private MockHttpServletResponse get(String path) throws Exception {
        return send(request("GET", path), controllers);
    }

    private MockHttpServletResponse send(MockHttpServletRequest request, FilterChain chain) throws ServletException, IOException {
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, chain);
        return response;
    }

    private static MockHttpServletRequest request(String method, String path) {
        return new MockHttpServletRequest(method, path);
    }

    private static TransportMapSynchronized announcementOf(UUID id, String provider, String externalId) {
        return new TransportMapSynchronized(id, provider, externalId, "A map", ZoneId.of("Europe/Madrid"), List.of());
    }

    private static String unzip(byte[] body) throws IOException {
        try (GZIPInputStream input = new GZIPInputStream(new ByteArrayInputStream(body))) {
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
