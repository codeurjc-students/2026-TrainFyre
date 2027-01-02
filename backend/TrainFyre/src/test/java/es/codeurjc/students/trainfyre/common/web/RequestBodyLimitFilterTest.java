package es.codeurjc.students.trainfyre.common.web;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.server.ContentTooLargeException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RequestBodyLimitFilterTest {

    private final RequestBodyLimitFilter filter = new RequestBodyLimitFilter();
    private final MockHttpServletResponse response = new MockHttpServletResponse();
    private int read;

    /** Reads the whole body, as a controller that receives JSON does. */
    private final FilterChain controllers = (request, _) -> read = request.getInputStream().readAllBytes().length;

    @Test
    void shouldLetABodyOfTheMaximumSizeThrough() throws Exception {
        filter.doFilter(requestOf(RequestBodyLimitFilter.MAX_BYTES, MediaType.APPLICATION_JSON_VALUE), response, controllers);

        assertThat(read).isEqualTo(RequestBodyLimitFilter.MAX_BYTES);
        assertThat(response.getStatus()).isEqualTo(200);
    }

    @Test
    void shouldAnswerThatTheBodyIsTooLargeWithoutReadingItWhenItsLengthSaysSo() throws Exception {
        filter.doFilter(requestOf(RequestBodyLimitFilter.MAX_BYTES + 1, MediaType.APPLICATION_JSON_VALUE), response, controllers);

        assertThat(read).isZero();
        assertThat(response.getStatus()).isEqualTo(413);
    }

    @Test
    void shouldStopReadingABodyThatDoesNotTellItsLengthWhenItPassesTheMaximum() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v2/auth/login") {
            @Override
            public int getContentLength() {
                return -1;
            }

            @Override
            public long getContentLengthLong() {
                return -1;
            }
        };
        request.setContent(new byte[RequestBodyLimitFilter.MAX_BYTES + 1]);

        assertThatThrownBy(() -> filter.doFilter(request, response, controllers)).isInstanceOf(ContentTooLargeException.class);
    }

    @Test
    void shouldLeaveTheFilesToTheirOwnLimit() throws Exception {
        filter.doFilter(requestOf(RequestBodyLimitFilter.MAX_BYTES + 1, MediaType.MULTIPART_FORM_DATA_VALUE), response, controllers);

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(read).isEqualTo(RequestBodyLimitFilter.MAX_BYTES + 1);
    }

    private static MockHttpServletRequest requestOf(int size, String contentType) {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v2/auth/login");
        request.setContentType(contentType);
        request.setContent(new byte[size]);
        return request;
    }
}
