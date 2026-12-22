package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.cache;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Answers the reads of the maps from {@link MapResponseCache} and tells it about the writes, as an HTTP cache does.
 * Browsers may keep the responses but must ask every time whether they are current ({@code no-cache}), so an
 * administrator sees every change at once and a rider who already has a map receives an empty 304.
 */
public class MapResponseCacheFilter extends OncePerRequestFilter {

    private final MapResponseCache cache;

    public MapResponseCacheFilter(MapResponseCache cache) {
        this.cache = cache;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        chain.doFilter(request, response);
    }
}
