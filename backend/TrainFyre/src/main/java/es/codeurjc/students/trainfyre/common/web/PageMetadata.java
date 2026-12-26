package es.codeurjc.students.trainfyre.common.web;

import java.util.Objects;

/**
 * What a page says about itself: the title of the tab and of the search results, the title that whoever receives its
 * link sees, a description, and whether search engines may show it. The texts are plain text, never HTML.
 *
 * @throws NullPointerException if a text is {@code null}
 */
public record PageMetadata(String title, String sharedTitle, String description, boolean indexed) {

    public PageMetadata {
        Objects.requireNonNull(title, "title should not be null");
        Objects.requireNonNull(sharedTitle, "shared title should not be null");
        Objects.requireNonNull(description, "description should not be null");
    }

    /** A page that search engines may show. */
    public static PageMetadata indexed(String title, String description) {
        return new PageMetadata(title, title, description, true);
    }

    /** A page that search engines should leave out: it is private, or it will be gone soon. */
    public static PageMetadata hidden(String title, String description) {
        return new PageMetadata(title, title, description, false);
    }

    public PageMetadata sharedAs(String newSharedTitle) {
        return new PageMetadata(title, newSharedTitle, description, indexed);
    }
}
