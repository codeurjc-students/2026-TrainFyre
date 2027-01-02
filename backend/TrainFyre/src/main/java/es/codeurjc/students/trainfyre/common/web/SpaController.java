package es.codeurjc.students.trainfyre.common.web;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.AllArgsConstructor;

import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Serves the pages of the client, with what each one says to search engines and to whoever receives its link. The
 * routes are the ones of {@code Routes.tsx}: any other address is a 404, which {@link NotFoundPageResolver} shows. The
 * page of an incidence belongs to its module.
 */
@RestController
@AllArgsConstructor
public class SpaController {

    /** An identifier in a route: an address with anything else does not exist. */
    public static final String ID = "{id:[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}}";

    private static final String HOME_PATH = "/";
    private static final String INCIDENCES_PATH = "/incidencias";
    private static final String STATISTICS_PATH = "/estadisticas";
    private static final String BOXES_PATH = "/insertar";
    private static final String PRIVACY_PATH = "/privacidad";
    private static final String LEGAL_NOTICE_PATH = "/aviso-legal";

    private static final PageMetadata HOME = PageMetadata.indexed(
            "Incidencias del transporte público hoy",
            "Consulta en un mapa las incidencias del transporte público en España y recibe avisos por correo solo de "
                    + "tus líneas. Cada vez con más redes.")
            .sharedAs("¿Hay incidencias en tu línea?");
    private static final PageMetadata INCIDENCES = PageMetadata.indexed(
            "Lista de incidencias del transporte público",
            "Incidencias vigentes y recientes del transporte público en España. Fíltralas por línea, gravedad, causa "
                    + "y fecha.");
    private static final PageMetadata STATISTICS = PageMetadata.indexed(
            "Estadísticas de incidencias del transporte público",
            "Qué líneas del transporte público tienen más incidencias, a qué horas empiezan y por qué causas, por "
                    + "día, semana, mes y año.");
    private static final PageMetadata BOXES = PageMetadata.indexed(
            "Pon TrainFyre en tu web",
            "Enseña en tu web el estado de una línea o de toda una red de transporte. Es gratis, se actualiza solo y "
                    + "basta con copiar y pegar.");
    private static final PageMetadata PRIVACY = PageMetadata.indexed(
            "Privacidad",
            "Qué datos tuyos usa TrainFyre, para qué y cómo borrarlos.");
    private static final PageMetadata LEGAL_NOTICE = PageMetadata.indexed(
            "Aviso legal",
            "Quién está detrás de TrainFyre y qué puedes esperar de la web.");
    private static final PageMetadata PRIVATE = PageMetadata.hidden(HOME.title(), HOME.description());

    private final ClientPages pages;

    @GetMapping(path = {HOME_PATH, "/index.html"}, produces = MediaType.TEXT_HTML_VALUE)
    public String home() {
        return pages.render(HOME_PATH, HOME);
    }

    @GetMapping(path = INCIDENCES_PATH, produces = MediaType.TEXT_HTML_VALUE)
    public String incidences() {
        return pages.render(INCIDENCES_PATH, INCIDENCES);
    }

    @GetMapping(path = STATISTICS_PATH, produces = MediaType.TEXT_HTML_VALUE)
    public String statistics() {
        return pages.render(STATISTICS_PATH, STATISTICS);
    }

    @GetMapping(path = BOXES_PATH, produces = MediaType.TEXT_HTML_VALUE)
    public String boxes() {
        return pages.render(BOXES_PATH, BOXES);
    }

    @GetMapping(path = PRIVACY_PATH, produces = MediaType.TEXT_HTML_VALUE)
    public String privacy() {
        return pages.render(PRIVACY_PATH, PRIVACY);
    }

    @GetMapping(path = LEGAL_NOTICE_PATH, produces = MediaType.TEXT_HTML_VALUE)
    public String legalNotice() {
        return pages.render(LEGAL_NOTICE_PATH, LEGAL_NOTICE);
    }

    @GetMapping(path = {
            "/acceso", "/registro", "/confirmar-correo", "/recuperar-contrasena", "/nueva-contrasena", "/cuenta",
            INCIDENCES_PATH + "/nueva", INCIDENCES_PATH + "/" + ID + "/editar",
            "/admin", "/admin/usuarios", "/admin/usuarios/" + ID, "/admin/mapas", "/admin/mapas/nuevo", "/admin/mapas/" + ID,
            "/admin/fuentes",
            BOXES_PATH + "/estado",
            BOXES_PATH + "/resumen",
            BOXES_PATH + "/incidencias",
            BOXES_PATH + "/puntualidad",
            BOXES_PATH + "/comparativa"
    }, produces = MediaType.TEXT_HTML_VALUE)
    public String privatePage() {
        return pages.render(HOME_PATH, PRIVATE);
    }

    @GetMapping(path = "/robots.txt", produces = MediaType.TEXT_PLAIN_VALUE)
    public String robots() {
        // The API is not forbidden: search engines need it to see the pages complete.
        return "User-agent: *\nAllow: /\n\nSitemap: " + pages.addressOf("/sitemap.xml") + "\n";
    }

    @GetMapping(path = "/sitemap.xml", produces = MediaType.APPLICATION_XML_VALUE)
    public String sitemap() {
        return Stream.of(HOME_PATH, INCIDENCES_PATH, STATISTICS_PATH, BOXES_PATH, PRIVACY_PATH, LEGAL_NOTICE_PATH)
                .map(path -> "<url><loc>" + pages.addressOf(path) + "</loc></url>")
                .collect(Collectors.joining("", "<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">", "</urlset>"));
    }
}
