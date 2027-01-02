package es.codeurjc.students.trainfyre.common.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.server.ContentTooLargeException;
import org.springframework.web.util.ContentCachingRequestWrapper;

import java.io.IOException;

/**
 * Rejects the requests whose body is larger than {@link #MAX_BYTES}, before it is turned into objects, which take much
 * more memory than the text. The files have their own limit, in {@code spring.servlet.multipart}.
 */
@Component
public class RequestBodyLimitFilter extends OncePerRequestFilter {

    static final int MAX_BYTES = 1024 * 1024;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (request.getContentLengthLong() > MAX_BYTES) {
            response.sendError(HttpStatus.CONTENT_TOO_LARGE.value());
            return;
        }

        chain.doFilter(new LimitedRequest(request), response);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return request.getContentType() != null && request.getContentType().startsWith("multipart/");
    }

    /** Counts what is read, for the bodies that do not tell their length. */
    private static final class LimitedRequest extends ContentCachingRequestWrapper {

        private LimitedRequest(HttpServletRequest request) {
            super(request, MAX_BYTES);
        }

        @Override
        protected void handleContentOverflow(int limit) {
            throw new ContentTooLargeException(null);
        }
    }
}
