package es.codeurjc.students.trainfyre.common.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.HtmlUtils;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;

/**
 * Writes the title, the description and the preview of a page in the HTML of the client, between its two marks. The
 * networks and most of the messaging applications that show a link do not run JavaScript, so they only see what the
 * server sends. The texts can come from a data provider and are always escaped.
 */
@Component
public class ClientPages {

    private static final String SITE = "TrainFyre";
    private static final String HOME = "/";
    private static final String START = "<!-- page -->";
    private static final String END = "<!-- /page -->";

    private final String client;
    private final String publicUrl;

    /**
     * @throws IllegalArgumentException if the public address is not one
     */
    public ClientPages(@Value("classpath:/static/index.html") Resource client,
                       @Value("${trainfyre.public-url}") String publicUrl) throws IOException {
        String address = URI.create(publicUrl).toString();
        this.publicUrl = address.endsWith("/") ? address.substring(0, address.length() - 1) : address;
        this.client = client.exists() ? client.getContentAsString(StandardCharsets.UTF_8) : "";
    }

    /**
     * @param path the path of the page, starting with a slash and without parameters
     * @throws ResponseStatusException with 404 if the server runs without the client, as it does in development
     */
    public String render(String path, PageMetadata page) {
        int start = client.indexOf(START);
        int end = client.indexOf(END);
        if (start < 0 || end < start) throw new ResponseStatusException(HttpStatus.NOT_FOUND);

        return client.substring(0, start) + head(path, page) + client.substring(end + END.length());
    }

    /** The complete address of a path of the application. */
    public String addressOf(String path) {
        return publicUrl + path;
    }

    private String head(String path, PageMetadata page) {
        String address = escape(addressOf(path));
        String description = escape(page.description());
        String head = """
                <title>%s · %s</title>
                <meta name="description" content="%s">
                <meta property="og:title" content="%s · %s">
                <meta property="og:description" content="%s">
                <meta property="og:url" content="%s">
                <meta property="og:image" content="%s">
                """.formatted(escape(page.title()), SITE, description, escape(page.sharedTitle()), SITE, description,
                address, escape(addressOf("/og-image.jpg")));

        return head + indexing(address, page) + (path.equals(HOME) ? siteName() : "");
    }

    private static String indexing(String address, PageMetadata page) {
        return page.indexed()
                ? "<link rel=\"canonical\" href=\"%s\">\n".formatted(address)
                : "<meta name=\"robots\" content=\"noindex\">\n";
    }

    /** The name that search engines show for the site (schema.org). Nothing in it comes from outside. */
    private String siteName() {
        return """
                <script type="application/ld+json">{"@context":"https://schema.org","@type":"WebSite","name":"%s","url":"%s"}</script>
                """.formatted(SITE, addressOf(HOME));
    }

    private static String escape(String text) {
        return HtmlUtils.htmlEscape(text.strip().replaceAll("\\s+", " "), StandardCharsets.UTF_8.name());
    }
}
