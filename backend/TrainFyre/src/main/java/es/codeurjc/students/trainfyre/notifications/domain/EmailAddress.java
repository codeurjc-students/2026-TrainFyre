package es.codeurjc.students.trainfyre.notifications.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * An address where an email can be delivered. It is stored trimmed and in lower case, so two spellings of the same
 * address are equal. The format accepted is the usual one ({@code local@domain.tld}): dot-separated words of letters,
 * digits and {@code _ % + -} before the {@code @}, and a domain of dot-separated labels ending in a top-level domain of
 * at least two letters. Anything else, such as spaces or line breaks that could inject mail headers, is rejected.
 *
 * @throws NullPointerException if {@code value} is {@code null}
 * @throws IllegalArgumentException if {@code value} is blank, longer than 254 characters or not an email address
 */
@ValueObject
public record EmailAddress(String value) {

    private static final int MAX_LENGTH = 254;
    private static final Pattern FORMAT =
            Pattern.compile("^[a-z0-9_%+-]++(?:\\.[a-z0-9_%+-]++)*+@(?:[a-z0-9-]++\\.)++[a-z]{2,}+$");

    public EmailAddress {
        Objects.requireNonNull(value, "email address should not be null");
        value = value.strip().toLowerCase(Locale.ROOT);
        if (value.isEmpty()) throw new IllegalArgumentException("email address should not be blank");
        if (value.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("email address should not be longer than " + MAX_LENGTH + " characters");
        }
        if (!FORMAT.matcher(value).matches()) throw new IllegalArgumentException("not an email address: " + value);
    }
}
