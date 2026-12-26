package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web;

import es.codeurjc.students.trainfyre.common.web.ClientPages;
import es.codeurjc.students.trainfyre.common.web.PageMetadata;
import es.codeurjc.students.trainfyre.common.web.SpaController;
import es.codeurjc.students.trainfyre.statistics.application.port.in.GetIncidencePreviewUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetIncidencePreviewQuery;
import es.codeurjc.students.trainfyre.statistics.domain.IncidencePreview;
import es.codeurjc.students.trainfyre.statistics.domain.Severity;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

/**
 * The page of an incidence, so that whoever receives its link sees the lines and what happens. Search engines leave it
 * out: an incidence is deleted a few days after it ends, and its result would lead nowhere.
 */
@RestController
@PrimaryAdapter
@AllArgsConstructor
public class IncidencePageController {

    /** The same limit as the emails: with more lines the title only counts them. */
    private static final int MAX_NAMED_LINES = 5;
    private static final int MAX_DESCRIPTION_LENGTH = 150;

    private final GetIncidencePreviewUseCase getIncidencePreview;
    private final ClientPages pages;

    @GetMapping(path = "/incidencias/" + SpaController.ID, produces = MediaType.TEXT_HTML_VALUE)
    public String page(@PathVariable UUID id) {
        return pages.render("/incidencias/" + id, describe(previewOf(id)));
    }

    private IncidencePreview previewOf(UUID id) {
        try {
            return getIncidencePreview.execute(new GetIncidencePreviewQuery(id));
        } catch (NoSuchElementException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, null, e);
        }
    }

    private static PageMetadata describe(IncidencePreview incidence) {
        return PageMetadata.hidden(
                linesOf(incidence.lineCodes()) + ": " + incidence.description().name(),
                shorten(nameOf(incidence.severity()) + ". " + incidence.description().summary()));
    }

    private static String linesOf(List<String> codes) {
        return codes.size() > MAX_NAMED_LINES ? codes.size() + " líneas" : String.join(", ", codes);
    }

    /** The words that fit, without a comma or a full stop before the ellipsis. */
    private static String shorten(String text) {
        if (text.length() <= MAX_DESCRIPTION_LENGTH) return text;

        int end = text.lastIndexOf(' ', MAX_DESCRIPTION_LENGTH);
        while (!Character.isLetterOrDigit(text.charAt(end - 1))) end--;

        return text.substring(0, end) + "…";
    }

    private static String nameOf(Severity severity) {
        return switch (severity) {
            case CRITICAL -> "Crítica";
            case HIGH -> "Alta";
            case MODERATE -> "Moderada";
            case LOW -> "Baja";
            case INFORMATIONAL -> "Informativa";
        };
    }
}
