package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.network.domain.HexColor;
import es.codeurjc.students.trainfyre.network.domain.LineColors;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * Colors of a line as they travel in a request: six hexadecimal digits, with or without a leading
 * {@code #}. Both are always sent together.
 */
public record LineColorsRequest(
        @NotBlank
        @Pattern(regexp = NetworkConstraints.COLOR_PATTERN)
        String color,

        @NotBlank
        @Pattern(regexp = NetworkConstraints.COLOR_PATTERN)
        String textColor
) {

    public LineColors toDomain() {
        return new LineColors(new HexColor(color), new HexColor(textColor));
    }
}
