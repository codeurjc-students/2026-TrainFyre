package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.cache;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.SneakyThrows;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingResponseWrapper;
import org.springframework.web.util.UriUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Answers the reads of the maps from {@link MapResponseCache} and tells it about the writes, as an HTTP cache does.
 * Browsers may keep the responses but must ask every time whether they are current ({@code no-cache}), so an
 * administrator sees every change at once and a rider who already has a map receives an empty 304.
 * <p>
 * An address has only one answer, so each controller behind this filter gives a single format. What a visitor adds to
 * the address and no controller reads is left out, because it would build the same answer again.
 */
public class MapResponseCacheFilter extends OncePerRequestFilter {

    private static final String GZIP = "gzip";
    /** The ones that the catalogue reads. A map, its lines and its stops have none. */
    private static final List<String> CATALOGUE_PARAMETERS = List.of("page", "size", "lineId");
    private static final Pattern MAP_BY_ID =
            Pattern.compile(MapResponseCache.MAPS_PATH + "/[0-9a-fA-F]{8}(?:-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}");

    private final MapResponseCache cache;

    public MapResponseCacheFilter(MapResponseCache cache) {
        this.cache = cache;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String path = pathOf(request);

        if (HttpMethod.GET.matches(request.getMethod())) {
            read(path, request, response, chain);
        } else {
            write(path, request, response, chain);
        }
    }

    private void read(String path, HttpServletRequest request, HttpServletResponse response, FilterChain chain) throws IOException {
        ContentCachingResponseWrapper answer = new ContentCachingResponseWrapper(response);

        Optional<CachedResponse> cached = cache.get(addressOf(path, request), () -> ask(chain, request, answer));

        if (cached.isPresent()) {
            send(cached.get(), request, response);
        } else {
            answer.copyBodyToResponse();
        }
    }

    private void write(String path, HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        try {
            chain.doFilter(request, response);
        } finally {
            cache.forgetWrittenAt(path);
        }
    }

    /** The answer of the controllers, or {@code null} if it is not a success. Their exceptions leave the filter as they are. */
    @SneakyThrows({ServletException.class, IOException.class})
    private static CachedResponse ask(FilterChain chain, HttpServletRequest request, ContentCachingResponseWrapper answer) {
        chain.doFilter(request, answer);

        return answer.getStatus() == HttpServletResponse.SC_OK
                ? CachedResponse.of(answer.getContentType(), answer.getContentAsByteArray())
                : null;
    }

    private static void send(CachedResponse cached, HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-cache");
        response.addHeader(HttpHeaders.VARY, HttpHeaders.ACCEPT_ENCODING);
        if (new ServletWebRequest(request, response).checkNotModified(cached.entityTag())) return;

        response.setContentType(cached.contentType());
        String acceptedEncodings = request.getHeader(HttpHeaders.ACCEPT_ENCODING);
        if (acceptedEncodings != null && acceptedEncodings.contains(GZIP)) {
            response.setHeader(HttpHeaders.CONTENT_ENCODING, GZIP);
            response.setContentLength(cached.size());
            cached.writeCompressedTo(response.getOutputStream());
        } else {
            cached.writePlainTo(response.getOutputStream());
        }
    }

    private static String addressOf(String path, HttpServletRequest request) {
        if (!path.equals(MapResponseCache.MAPS_PATH)) return path;

        String parameters = CATALOGUE_PARAMETERS.stream()
                .filter(name -> request.getParameter(name) != null)
                .map(name -> name + "=" + String.join(",", request.getParameterValues(name)))
                .collect(Collectors.joining("&"));
        return parameters.isEmpty() ? path : path + "?" + parameters;
    }

    /** The decoded path, with the id of the map in lower case, so each map has only one address by its id. */
    private static String pathOf(HttpServletRequest request) {
        String path = UriUtils.decode(request.getRequestURI(), StandardCharsets.UTF_8);
        Matcher mapById = MAP_BY_ID.matcher(path);

        return mapById.lookingAt() ? mapById.group().toLowerCase(Locale.ROOT) + path.substring(mapById.end()) : path;
    }
}
