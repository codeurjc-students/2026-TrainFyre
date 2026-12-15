package es.codeurjc.students.trainfyre.ingest.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * The colors of a line as a provider publishes them: {@code color} is the background and {@code textColor} the
 * text drawn over it. Each is six hexadecimal digits that may start with {@code #}; they are stripped and kept in
 * uppercase without the {@code #}, so {@code "#ff0000"} and {@code "FF0000"} are the same color.
 *
 * @throws NullPointerException if any color is {@code null}
 * @throws IllegalArgumentException if any color is not six hexadecimal digits
 */
@ValueObject
public record LineColors(String color, String textColor) {

    private static final String HASH_PREFIX = "#";
    private static final Pattern SIX_HEX_DIGITS = Pattern.compile("[A-F0-9]{6}");

    public LineColors {
        color = normalize(color, "color");
        textColor = normalize(textColor, "text color");
    }

    private static String normalize(String raw, String name) {
        Objects.requireNonNull(raw, name + " should not be null");

        String stripped = raw.strip();
        String digits = (stripped.startsWith(HASH_PREFIX) ? stripped.substring(HASH_PREFIX.length()) : stripped)
                .toUpperCase(Locale.ROOT);
        if (!SIX_HEX_DIGITS.matcher(digits).matches()) {
            throw new IllegalArgumentException(name + " should be six hexadecimal digits: " + raw);
        }
        return digits;
    }
}
