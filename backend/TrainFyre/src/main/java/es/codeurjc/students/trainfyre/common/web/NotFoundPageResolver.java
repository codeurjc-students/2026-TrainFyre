package es.codeurjc.students.trainfyre.common.web;

import jakarta.servlet.http.HttpServletRequest;
import lombok.AllArgsConstructor;
import org.springframework.boot.webmvc.autoconfigure.error.ErrorViewResolver;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.ModelAndView;

import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Shows the client, which has a page for what does not exist, when a browser asks for an address or a file that is not
 * there. The answer is still a 404, and whoever does not ask for HTML receives the error of the API.
 */
@Component
@AllArgsConstructor
public class NotFoundPageResolver implements ErrorViewResolver {

    private static final PageMetadata NOT_FOUND = PageMetadata.hidden(
            "Página no encontrada", "Esta dirección no existe o ya no está disponible.");

    private final ClientPages pages;

    @Override
    public ModelAndView resolveErrorView(HttpServletRequest request, HttpStatus status, Map<String, Object> model) {
        if (status != HttpStatus.NOT_FOUND) return null;

        String html = pages.render("/", NOT_FOUND);

        return new ModelAndView((values, currentRequest, response) -> {
            response.setContentType(MediaType.TEXT_HTML_VALUE);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.getWriter().write(html);
        });
    }
}
