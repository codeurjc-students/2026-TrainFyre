package es.codeurjc.students.trainfyre.common.web;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.servlet.ModelAndView;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotFoundPageResolverTest {

    private final MockHttpServletRequest request = new MockHttpServletRequest();

    @Mock
    private ClientPages pages;

    @Test
    void shouldShowThePageOfTheClientHiddenFromSearchEnginesWhenNothingIsFound() throws Exception {
        when(pages.render(any(), argThat(page -> !page.indexed()))).thenReturn("<p>Página no encontrada</p>");
        MockHttpServletResponse response = new MockHttpServletResponse();

        ModelAndView page = new NotFoundPageResolver(pages).resolveErrorView(request, HttpStatus.NOT_FOUND, Map.of());
        page.getView().render(Map.of(), request, response);

        assertThat(response.getContentAsString()).isEqualTo("<p>Página no encontrada</p>");
        assertThat(response.getContentType()).isEqualTo("text/html;charset=UTF-8");
    }

    @Test
    void shouldLeaveTheOtherErrorsAsTheyAre() {
        assertThat(new NotFoundPageResolver(pages).resolveErrorView(request, HttpStatus.INTERNAL_SERVER_ERROR, Map.of())).isNull();
    }
}
